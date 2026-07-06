import com.sun.net.httpserver.HttpServer;
import db.Database;
import web.ApiHandler;
import web.StaticFileHandler;

import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * Entry point for the CineBook web server.
 * Uses only classes bundled with the JDK (com.sun.net.httpserver) so the
 * project builds and runs with nothing more than a JDK — no application
 * server, no framework jars to download.
 */
public class Main {
    public static void main(String[] args) throws Exception {
        int port = 8080;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        Database db = new Database("data");

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api", new ApiHandler(db));
        server.createContext("/", new StaticFileHandler(Path.of("public").toAbsolutePath()));
        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();

        System.out.println("CineBook server running at http://localhost:" + port);
        System.out.println("Data directory: " + Path.of("data").toAbsolutePath());
    }
}
