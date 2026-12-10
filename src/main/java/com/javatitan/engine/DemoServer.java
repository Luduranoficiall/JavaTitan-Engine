package com.javatitan.engine;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Demonstração pública e isolada do JavaTitan-Engine.
 * Eu não uso JWT, banco, TLS próprio nem dados reais aqui. O cálculo é
 * limitado, fictício e sem persistência. A API de produção continua sendo
 * MotorFinanceiro, com credenciais obrigatórias no ambiente.
 */
public final class DemoServer {
    private DemoServer() {}

    public static void main(String[] args) throws IOException {
        int port = portFromEnv();
        HttpServer server = start(port);
        System.out.println("JavaTitan demo na porta " + server.getAddress().getPort());
        Runtime.getRuntime().addShutdownHook(new Thread(() -> server.stop(1)));
    }

    static HttpServer start(int port) throws IOException {
        RequestLimiter limiter = new RequestLimiter(60, 60_000L);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", ex -> {
            if (!"GET".equalsIgnoreCase(ex.getRequestMethod())) {
                HttpResponses.sendJson(ex, 405, HttpResponses.errorJson(405, "Metodo nao permitido", null), null);
                return;
            }
            HttpResponses.sendJson(ex, 200, "{\"status\":\"UP\",\"mode\":\"demo-ficticia\"}", null);
        });
        server.createContext("/api/demo/calcular", ex -> handleDemo(ex, limiter));
        server.createContext("/", DemoServer::handlePage);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
        return server;
    }

    private static void handleDemo(HttpExchange ex, RequestLimiter limiter) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            HttpResponses.sendJson(ex, 405, HttpResponses.errorJson(405, "Metodo nao permitido", null), null);
            return;
        }
        String key = ex.getRemoteAddress() == null ? "unknown" : ex.getRemoteAddress().getAddress().getHostAddress();
        if (!limiter.tryAcquire(key)) {
            HttpResponses.sendJson(ex, 429, HttpResponses.errorJson(429, "Muitas requisicoes", null), null);
            return;
        }
        try {
            String json = HttpRequestReader.readBodyLimited(ex, 4096);
            BigDecimal bruto = JsonUtils.readRequiredBigDecimal(json, "valorBruto");
            MotorFinanceiroEspecialista.validarValorBruto(bruto);
            if (bruto.compareTo(new BigDecimal("1000000")) > 0) {
                throw new IllegalArgumentException("A demonstracao aceita valorBruto de ate 1000000.");
            }
            Plano plano = Plano.from(JsonUtils.readRequiredString(json, "plano"));
            BigDecimal taxaValor = bruto.multiply(plano.taxa()).setScale(2, RoundingMode.HALF_UP);
            BigDecimal liquido = bruto.subtract(taxaValor).setScale(2, RoundingMode.HALF_UP);
            String body = String.format(Locale.ROOT,
                "{\"ficticio\":true,\"plano\":\"%s\",\"valorBruto\":%.2f,\"taxaAplicada\":%.2f,\"valorLiquido\":%.2f,\"status\":\"DEMO_SEM_PERSISTENCIA\"}",
                plano.name(), bruto, taxaValor, liquido);
            HttpResponses.sendJson(ex, 200, body, null);
        } catch (RequestValidationException e) {
            HttpResponses.sendJson(ex, e.status(), HttpResponses.errorJson(e.status(), e.getMessage(), null), null);
        } catch (IllegalArgumentException e) {
            HttpResponses.sendJson(ex, 400, HttpResponses.errorJson(400, e.getMessage(), null), null);
        }
    }

    private static void handlePage(HttpExchange ex) throws IOException {
        if (!"/".equals(ex.getRequestURI().getPath())) {
            HttpResponses.sendJson(ex, 404, HttpResponses.errorJson(404, "Nao encontrado", null), null);
            return;
        }
        byte[] bytes = PAGE.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.getResponseHeaders().set("X-Frame-Options", "DENY");
        ex.getResponseHeaders().set("Referrer-Policy", "no-referrer");
        ex.getResponseHeaders().set("Content-Security-Policy", "default-src 'self'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; base-uri 'none'; form-action 'self'");
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static int portFromEnv() {
        String raw = System.getenv("PORT");
        if (raw == null || raw.isBlank()) {
            raw = System.getenv("JAVATITAN_PORT");
        }
        if (raw == null || raw.isBlank()) {
            return 8080;
        }
        int port = Integer.parseInt(raw.trim());
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("PORT fora do intervalo.");
        }
        return port;
    }

    private static final String PAGE = """
        <!doctype html><html lang="pt-BR"><head><meta charset="utf-8">
        <meta name="viewport" content="width=device-width,initial-scale=1">
        <title>JavaTitan-Engine | Luduranoficiall</title>
        <style>body{margin:0;font-family:system-ui,sans-serif;background:#0b0b0f;color:#f5f0df}main{max-width:760px;margin:auto;padding:48px 20px}h1{font-size:2.4rem}.gold{color:#d8b45a}.card{background:#15151d;border:1px solid #343442;border-radius:18px;padding:24px}label{display:block;margin:14px 0 6px}input,select{width:100%;padding:12px;border-radius:10px;border:1px solid #444;background:#0b0b0f;color:#fff;box-sizing:border-box}button,a.btn{display:inline-block;margin-top:18px;padding:12px 18px;border:0;border-radius:10px;background:#d8b45a;color:#111;font-weight:700;text-decoration:none;cursor:pointer}pre{white-space:pre-wrap;background:#08080b;padding:16px;border-radius:12px}</style>
        </head><body><main><p class="gold">Luduranoficiall</p><h1>JavaTitan-Engine</h1>
        <p>Eu desenvolvo este motor em Java puro para processamento de dados e regras financeiras, com validações e relatórios. Esta página é só uma demonstração com dados fictícios, sem cadastro, sem banco e sem guardar o que você digitar.</p>
        <p><strong>Implantação a partir de R$ 7.997.</strong> Mensalidade de Operação do JavaTitan-Engine a partir de R$ 497/mês, quando contratada.</p>
        <section class="card"><label for="valor">Valor bruto fictício</label><input id="valor" type="number" min="0.01" max="1000000" step="0.01" value="1000.00">
        <label for="plano">Plano de exemplo</label><select id="plano"><option>STARTER</option><option selected>PRO</option><option>VIP</option></select>
        <button id="calcular" type="button">Calcular demonstração</button><pre id="saida">Pronto para testar.</pre></section>
        <p>Volume e desempenho só são afirmados depois de teste com os dados e o ambiente do cliente. Taxa aplicada, nesta API, é o valor monetário calculado, não a alíquota.</p>
        <a class="btn" href="https://wa.me/5512996262600">Falar comigo no WhatsApp</a>
        <script>document.getElementById('calcular').onclick=async()=>{const s=document.getElementById('saida');s.textContent='Calculando...';try{const r=await fetch('/api/demo/calcular',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({valorBruto:Number(document.getElementById('valor').value),plano:document.getElementById('plano').value})});s.textContent=JSON.stringify(await r.json(),null,2)}catch(e){s.textContent='Falha na demonstração.'}};</script>
        </main></body></html>
        """;
}
