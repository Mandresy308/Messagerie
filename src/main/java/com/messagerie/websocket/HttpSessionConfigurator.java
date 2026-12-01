package com.messagerie.websocket;

import jakarta.servlet.http.HttpSession;

import jakarta.websocket.HandshakeResponse;
import jakarta.websocket.server.HandshakeRequest;
import jakarta.websocket.server.ServerEndpointConfig;

public class HttpSessionConfigurator extends ServerEndpointConfig.Configurator {

    @Override
    public void modifyHandshake(
            ServerEndpointConfig config,
            HandshakeRequest request,
            HandshakeResponse response) {

        Object sessionObject = request.getHttpSession();

        if (sessionObject instanceof HttpSession) {

            HttpSession httpSession = (HttpSession) sessionObject;

            Object utilisateurId = httpSession.getAttribute("utilisateurId");

            if (utilisateurId != null) {
                config.getUserProperties().put(
                    "utilisateurId",
                    utilisateurId
                );
            }
        }
    }
}