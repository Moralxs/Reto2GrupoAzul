const express = require('express');
const pc = require('picocolors');

const port = 5086;
const verde = pc.green;
const rojo = pc.red;

const app = express();

app.use(express.json());

app.use((req, res, next) =>{
    res.on("finish", () => {
        const status = res.statusCode < 400 ? verde : rojo;
        const metodo = req.method;
        const url = req.url;

        console.log(status(`[Metodo: ${metodo}] Codigo devuelto: ${res.statusCode} Url: ${url}`));
    });
    next();
});

app.get("Api/Clientes", (req, res) => {
    //res.json(json con todos los datos);
});

app.use((req, res) =>{
    res.status(404).send("Pagina no encontrada.");
});

app.listen(port, () =>{
    console.log(verde(`Servidor corriendo y escuchando en: http://127.0.0.0:${port}`));
});