const EMAIL = /[A-Z0-9._%+-]+@[A-Z0-9.-]+\.[A-Z]{2,}/gi;
const CPF = /\b\d{3}\.?\d{3}\.?\d{3}-?\d{2}\b/g;
const CNPJ = /\b\d{2}\.?\d{3}\.?\d{3}\/?\d{4}-?\d{2}\b/g;
const SEGREDO = /"(senha|password|token|accessToken|access_token|authorization)"\s*:\s*"[^"]*"/gi;
const BEARER = /Bearer\s+[A-Za-z0-9._~+/-]+=*/gi;

export function mascarar(texto: string): string {
  return texto
    .replace(BEARER, 'Bearer ***')
    .replace(SEGREDO, '"$1":"***"')
    .replace(CNPJ, '**.***.***/****-**')
    .replace(CPF, '***.***.***-**')
    .replace(EMAIL, (email) => {
      const [nome, dominio] = email.split('@');
      const visivel = nome.slice(0, 1);
      return `${visivel}***@${dominio}`;
    });
}
