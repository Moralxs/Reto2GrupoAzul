const fs = require('fs');
const path = require('path');
const nodemailer = require('nodemailer');

const DESTINO = process.env.CORREO_DELEGACION || 'xabiermorales03@gmail.com';
const CARPETA = path.join(__dirname, 'exportaciones');

// Guarda el JSON en API/exportaciones y, si hay SMTP configurado en .env, envía el aviso.
async function exportarYAvisar(datos) {
    fs.mkdirSync(CARPETA, { recursive: true });
    const marca = new Date().toISOString().replace(/[:.]/g, '-');
    const nombre = `decasport_cambios_${marca}.json`;
    const ruta = path.join(CARPETA, nombre);
    const contenido = JSON.stringify(datos, null, 2);
    fs.writeFileSync(ruta, contenido, 'utf8');

    if (!process.env.SMTP_HOST) {
        return { archivo: nombre, destinatario: DESTINO, correoEnviado: false, motivo: 'SMTP no configurado en API/.env' };
    }

    const transporte = nodemailer.createTransport({
        host: process.env.SMTP_HOST,
        port: Number(process.env.SMTP_PORT || 587),
        secure: Number(process.env.SMTP_PORT) === 465,
        auth: process.env.SMTP_USER ? { user: process.env.SMTP_USER, pass: process.env.SMTP_PASS } : undefined,
    });
    const cambios = Array.isArray(datos.cambios) ? datos.cambios.length : 0;
    await transporte.sendMail({
        from: process.env.SMTP_FROM || process.env.SMTP_USER,
        to: DESTINO,
        subject: `DecaSport · Envío a delegación (${cambios} cambios)`,
        text: `El usuario ${datos.usuario || 'desconocido'} ha enviado ${cambios} cambios a la delegación.\nSe adjunta el JSON.`,
        attachments: [{ filename: nombre, content: contenido, contentType: 'application/json' }],
    });
    return { archivo: nombre, destinatario: DESTINO, correoEnviado: true };
}

module.exports = { exportarYAvisar };
