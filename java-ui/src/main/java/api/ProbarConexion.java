package api;

import java.net.URI;
import java.net.http.*;
import util.Config;

public class ProbarConexion {
    public static void main(String[] args) throws Exception {
        var peticion = HttpRequest.newBuilder(URI.create(Config.get("api.url", "") + "/productos"))
                .header("Authorization", "Bearer " + Config.get("api.token", ""))
                .build();
        var respuesta = HttpClient.newHttpClient()
                .send(peticion, HttpResponse.BodyHandlers.ofString());
        System.out.println(respuesta.statusCode());
        System.out.println(respuesta.body());
    }
}