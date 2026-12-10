package com.javatitan.engine;

import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

public final class JavaTitanTests {
    private static int passed;

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.forLanguageTag("pt-BR"));
        String secret = ephemeral(48);
        JwtConfig jwt = new JwtConfig(secret, "teste", "javatitan", true, 0);

        check(MotorRegrasElite.processar(Plano.PRO, new BigDecimal("1000.00")).compareTo(new BigDecimal("850.00")) == 0, "regra PRO");
        check(MotorRegrasElite.processar(Plano.VIP, new BigDecimal("1000.00")).compareTo(new BigDecimal("980.00")) == 0, "regra VIP");
        rejects(() -> MotorFinanceiroEspecialista.validarValorBruto(BigDecimal.ZERO), "zero rejeitado");
        rejects(() -> MotorFinanceiroEspecialista.validarValorBruto(new BigDecimal("-1")), "negativo rejeitado");
        rejects(() -> MotorFinanceiroEspecialista.validarValorBruto(new BigDecimal("1.234")), "escala rejeitada");
        rejects(() -> MotorFinanceiroEspecialista.validarValorBruto(new BigDecimal("1000000000001")), "teto rejeitado");
        rejects(() -> JsonUtils.readString("{\"plano\":\"PRO\",\"plano\":\"VIP\"}", "plano"), "duplicado rejeitado");
        check(JsonUtils.escapeJson("a\u0001b").contains("\\u0001"), "controle escapado");

        String token = TokenGenerator.generateToken(secret, "PRO", 600, "teste", "javatitan");
        check(ValidadorSeguranca.validarAcesso(token, Plano.PRO, jwt), "JWT valido");
        check(!ValidadorSeguranca.validarAcesso(token, Plano.VIP, jwt), "JWT plano errado");
        check(!ValidadorSeguranca.validarAcesso(TokenGenerator.generateToken(ephemeral(48), "PRO", 600, "teste", "javatitan"), Plano.PRO, jwt), "JWT assinatura errada");
        check(!ValidadorSeguranca.validarAcesso(TokenGenerator.generateToken(secret, "PRO", -10, "teste", "javatitan"), Plano.PRO, jwt), "JWT expirado");

        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        var encrypted = CryptoUtils.encrypt("dado ficticio", key);
        check("dado ficticio".equals(CryptoUtils.decrypt(encrypted, key)), "AES-GCM ida e volta");
        byte[] raw = Base64.getDecoder().decode(encrypted.data());
        raw[0] ^= 1;
        var tampered = new CryptoUtils.EncryptedPayload(encrypted.iv(), Base64.getEncoder().encodeToString(raw));
        rejects(() -> CryptoUtils.decrypt(tampered, key), "AES-GCM adulterado");

        RequestLimiter limiter = new RequestLimiter(2, 60_000);
        check(limiter.tryAcquire("a") && limiter.tryAcquire("a") && !limiter.tryAcquire("a"), "rate limit");

        if (java.util.Arrays.asList(args).contains("--skip-http")) {
            System.out.println(passed + "/" + passed + " testes de nucleo passaram, HTTP conferido por cliente externo");
            return;
        }
        int port = freePort();
        AppConfig app = new AppConfig(port, 2, 2, 0, false, 4096, 5000, 100, true);
        var handle = MotorFinanceiro.startServer(app, jwt, new DbConfig(null, null, null, null),
            new CryptoConfig(false, null), new TlsConfig(false, null, null, null, null, null, null, null, false));
        try {
            var smoke = TccSmokeTest.runReport("http://127.0.0.1:" + port, token, new CryptoConfig(false, null), null);
            check(smoke.passed(), "smoke existente " + smoke.toJson());
            HttpClient client = HttpClient.newHttpClient();
            String payload = "{\"idCliente\":\"" + UUID.randomUUID() + "\",\"valorBruto\":1000.00,\"plano\":\"PRO\"}";
            HttpResponse<String> ok = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/calcular"))
                .header("Content-Type", "application/json").header("Authorization", "Bearer " + token)
                .header("X-Request-Id", "invalido com espaco e quebra")
                .POST(HttpRequest.BodyPublishers.ofString(payload)).build(), HttpResponse.BodyHandlers.ofString());
            check(ok.statusCode() == 200 && ok.body().contains("\"valorLiquido\":850.00"), "JSON ponto decimal em pt-BR");
            check(ok.headers().firstValue("X-Request-Id").orElse("").matches("[A-Za-z0-9._-]{1,64}"), "request id saneado");
            HttpResponse<String> noAuth = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/calcular"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(payload)).build(),
                HttpResponse.BodyHandlers.ofString());
            check(noAuth.statusCode() == 401, "sem JWT 401");
        } finally {
            handle.close();
        }

        HttpServer demo = DemoServer.start(0);
        try {
            int demoPort = demo.getAddress().getPort();
            HttpClient client = HttpClient.newHttpClient();
            var page = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + demoPort + "/")).GET().build(), HttpResponse.BodyHandlers.ofString());
            check(page.statusCode() == 200 && page.body().contains("a partir de R$ 7.997") && page.body().contains("https://wa.me/5512996262600"), "demo pagina preco e WhatsApp");
            var calc = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + demoPort + "/api/demo/calcular"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString("{\"valorBruto\":1000.00,\"plano\":\"PRO\"}")).build(),
                HttpResponse.BodyHandlers.ofString());
            check(calc.statusCode() == 200 && calc.body().contains("\"valorLiquido\":850.00") && calc.body().contains("DEMO_SEM_PERSISTENCIA"), "demo calculo");
            var big = client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + demoPort + "/api/demo/calcular"))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString("{\"valorBruto\":1000001,\"plano\":\"PRO\"}")).build(),
                HttpResponse.BodyHandlers.ofString());
            check(big.statusCode() == 400, "demo limite");
        } finally {
            demo.stop(0);
        }

        System.out.println(passed + "/" + passed + " testes passaram");
    }

    private static String ephemeral(int bytes) {
        byte[] raw = new byte[bytes];
        new SecureRandom().nextBytes(raw);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    }

    private static int freePort() throws Exception {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        }
    }

    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError("Falhou: " + name);
        passed++;
        System.out.println("OK " + name);
    }

    private static void rejects(Runnable action, String name) {
        try {
            action.run();
        } catch (RuntimeException expected) {
            check(true, name);
            return;
        }
        throw new AssertionError("Deveria rejeitar: " + name);
    }
}
