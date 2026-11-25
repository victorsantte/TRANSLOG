import { mascarar } from '../diagnostico/mascara';

test('a máscara esconde segredo, documento e e-mail', () => {
  expect(mascarar('Authorization: Bearer aaa.bbb.ccc')).toBe('Authorization: Bearer ***');
  expect(mascarar('{"senha":"Admin@12345","token":"segredo"}')).toBe(
    '{"senha":"***","token":"***"}',
  );
  expect(mascarar('cpf 123.456.789-09')).toBe('cpf ***.***.***-**');
  expect(mascarar('cnpj 12.345.678/0001-90')).toBe('cnpj **.***.***/****-**');
  expect(mascarar('admin@translog.local')).toBe('a***@translog.local');
});
