import s from './Cadastro.module.css';
export type Contato = { inscricaoEstadual?: string; telefone?: string; email?: string };
export function ContatoParte({
  papel,
  valor,
  alterar,
  desabilitado = false,
}: {
  papel: string;
  valor?: Contato;
  alterar?: (v: Contato) => void;
  desabilitado?: boolean;
}) {
  return (
    <fieldset className={s.grade} disabled={desabilitado}>
      <legend>Dados fiscais e contato do {papel}</legend>
      {(['inscricaoEstadual', 'telefone', 'email'] as const).map((k) => (
        <label key={k}>
          {{ inscricaoEstadual: 'Inscrição estadual', telefone: 'Telefone', email: 'E-mail' }[k]} do{' '}
          {papel}
          <input
            name={papel + k}
            type={k === 'email' ? 'email' : k === 'telefone' ? 'tel' : 'text'}
            maxLength={k === 'email' ? 150 : 20}
            {...(alterar
              ? {
                  value: valor?.[k] ?? '',
                  onChange: (e: React.ChangeEvent<HTMLInputElement>) =>
                    alterar({ ...valor, [k]: e.target.value }),
                }
              : { defaultValue: valor?.[k] ?? '' })}
          />
        </label>
      ))}
      <small>Os dados informados atualizam o cadastro compartilhado deste CPF ou CNPJ.</small>
    </fieldset>
  );
}
export function lerContato(form: FormData, papel: string): Contato {
  const campo = (k: string) => String(form.get(papel + k) ?? '').trim();
  return {
    inscricaoEstadual: campo('inscricaoEstadual'),
    telefone: campo('telefone'),
    email: campo('email'),
  };
}
export function preenchidos(v: Contato): Contato {
  return Object.fromEntries(
    Object.entries(v)
      .map(([k, x]) => [k, x?.trim()])
      .filter(([, x]) => Boolean(x)),
  );
}
