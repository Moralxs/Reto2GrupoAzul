const crypto = require('crypto');

// Formato de decasport_mongodb.js: scrypt$N$r$p$<sal hex>$<hash hex>
const N = 32768;
const R = 8;
const P = 3;
const LONGITUD = 64;

function derivar(password, sal, n, r, p, longitud) {
    return crypto.scryptSync(password, sal, longitud, { N: n, r, p, maxmem: 256 * n * r });
}

function hashPassword(password) {
    const sal = crypto.randomBytes(16);
    const hash = derivar(password, sal, N, R, P, LONGITUD);
    return `scrypt$${N}$${R}$${P}$${sal.toString('hex')}$${hash.toString('hex')}`;
}

function verificarPassword(password, guardado) {
    const partes = String(guardado || '').split('$');
    if (partes.length !== 6 || partes[0] !== 'scrypt') return false;
    const [, n, r, p, salHex, hashHex] = partes;
    const esperado = Buffer.from(hashHex, 'hex');
    // La sal se usa como bytes; si el hash se generó con la sal en texto, también se acepta.
    for (const sal of [Buffer.from(salHex, 'hex'), Buffer.from(salHex, 'utf8')]) {
        const calculado = derivar(password, sal, Number(n), Number(r), Number(p), esperado.length);
        if (crypto.timingSafeEqual(calculado, esperado)) return true;
    }
    return false;
}

module.exports = { hashPassword, verificarPassword };
