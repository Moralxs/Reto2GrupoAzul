const { MongoClient, Decimal128 } = require('mongodb');

const uri = process.env.MONGODB_URI || 'mongodb://127.0.0.1:27017';
const nombreBD = process.env.MONGODB_DB || 'decasport';

const cliente = new MongoClient(uri);
let bd = null;

async function conectar() {
    await cliente.connect();
    bd = cliente.db(nombreBD);
    await prepararReuniones();
    return bd;
}

function col(nombre) {
    if (!bd) throw new Error('La base de datos no está conectada');
    return bd.collection(nombre);
}

// La colección "reuniones" no está en decasport_mongodb.js: se crea aquí si falta.
async function prepararReuniones() {
    const existe = await bd.listCollections({ name: 'reuniones' }).hasNext();
    if (existe) return;
    await bd.createCollection('reuniones', {
        validator: {
            $jsonSchema: {
                bsonType: 'object',
                required: ['_id', 'partner_id', 'usuario_id', 'fecha', 'asunto'],
                properties: {
                    _id: { bsonType: 'int' },
                    partner_id: { bsonType: 'int' },
                    usuario_id: { bsonType: 'int' },
                    fecha: { bsonType: 'date' },
                    asunto: { bsonType: 'string', maxLength: 200 },
                },
            },
        },
        collation: { locale: 'es', strength: 1 },
    });
    await bd.collection('reuniones').createIndex({ fecha: 1 });
}

// Los _id son enteros que asigna la aplicación: siguiente = máximo + 1.
async function siguienteId(nombre, campo = '_id') {
    const ultimo = await col(nombre).find({}, { projection: { [campo]: 1 } })
        .sort({ [campo]: -1 }).limit(1).next();
    return ultimo ? Number(ultimo[campo]) + 1 : 1;
}

function decimal(valor) {
    return Decimal128.fromString(Number(valor).toFixed(2));
}

// Convierte Decimal128 a texto y fechas a ISO para que el JSON sea simple de leer en Java.
function limpiar(valor) {
    if (valor instanceof Decimal128) return valor.toString();
    if (valor instanceof Date) return valor.toISOString();
    if (Array.isArray(valor)) return valor.map(limpiar);
    if (valor && typeof valor === 'object') {
        const salida = {};
        for (const [k, v] of Object.entries(valor)) salida[k] = limpiar(v);
        return salida;
    }
    return valor;
}

module.exports = { conectar, col, siguienteId, decimal, limpiar };
