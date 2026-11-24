const nome = process.argv[2] ?? 'script';
const falta = process.argv[3] ?? 'casos';
console.error(`${nome}: não ficou verde. Não cobriu: ${falta}.`);
process.exit(1);
