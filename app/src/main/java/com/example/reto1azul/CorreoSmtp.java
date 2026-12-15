package com.example.reto1azul;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.Properties;

import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;

/**
 * Envío de correo por SMTP con archivos adjuntos (librería android-mail).
 * Servidor, usuario, contraseña y destinatario vienen de local.properties
 * a través de BuildConfig (ver app/build.gradle.kts).
 *
 * IMPORTANTE: enviar(...) hace red, así que hay que llamarlo desde un hilo
 * secundario; en el hilo principal Android lanza NetworkOnMainThreadException.
 */
public final class CorreoSmtp {
    private static final int TIEMPO_ESPERA_MS = 20000;

    private CorreoSmtp() {}

    /** true si local.properties tiene usuario, contraseña y destinatario. */
    public static boolean configurado() {
        return !BuildConfig.SMTP_USER.isEmpty()
                && !BuildConfig.SMTP_PASSWORD.isEmpty()
                && !BuildConfig.SMTP_TO.isEmpty();
    }

    public static String destinatario() {
        return BuildConfig.SMTP_TO;
    }

    public static void enviar(String asunto, String cuerpo, File... adjuntos)
            throws MessagingException, IOException {
        Properties props = new Properties();
        props.put("mail.smtp.host", BuildConfig.SMTP_HOST);
        props.put("mail.smtp.port", String.valueOf(BuildConfig.SMTP_PORT));
        props.put("mail.smtp.auth", "true");
        if (BuildConfig.SMTP_PORT == 465) {
            props.put("mail.smtp.ssl.enable", "true");          // SSL desde el principio
        } else {
            props.put("mail.smtp.starttls.enable", "true");     // 587: pasa a TLS tras conectar
            props.put("mail.smtp.starttls.required", "true");
        }
        props.put("mail.smtp.ssl.checkserveridentity", "true");
        props.put("mail.smtp.connectiontimeout", String.valueOf(TIEMPO_ESPERA_MS));
        props.put("mail.smtp.timeout", String.valueOf(TIEMPO_ESPERA_MS));
        props.put("mail.smtp.writetimeout", String.valueOf(TIEMPO_ESPERA_MS));

        Session sesion = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(BuildConfig.SMTP_USER, BuildConfig.SMTP_PASSWORD);
            }
        });

        MimeMessage mensaje = new MimeMessage(sesion);
        mensaje.setFrom(new InternetAddress(BuildConfig.SMTP_USER, "DecaSport", "UTF-8"));
        mensaje.setRecipients(Message.RecipientType.TO, InternetAddress.parse(BuildConfig.SMTP_TO));
        mensaje.setSubject(asunto, "UTF-8");
        mensaje.setSentDate(new Date());

        // Parte 1: el texto del correo. Partes siguientes: un adjunto por archivo.
        MimeMultipart partes = new MimeMultipart();
        MimeBodyPart texto = new MimeBodyPart();
        texto.setText(cuerpo, "UTF-8");
        partes.addBodyPart(texto);
        for (File archivo : adjuntos) {
            MimeBodyPart adjunto = new MimeBodyPart();
            adjunto.attachFile(archivo, tipo(archivo), null);
            partes.addBodyPart(adjunto);
        }
        mensaje.setContent(partes);

        Transport.send(mensaje);
    }

    private static String tipo(File archivo) {
        String nombre = archivo.getName().toLowerCase();
        if (nombre.endsWith(".json")) return "application/json; charset=UTF-8";
        if (nombre.endsWith(".csv")) return "text/csv; charset=UTF-8";
        return "application/octet-stream";
    }
}
