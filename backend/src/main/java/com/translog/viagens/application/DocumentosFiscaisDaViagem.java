package com.translog.viagens.application;

import java.util.List;

/** Interface com o contexto fiscal (RN-14): a Etapa 7 a implementa de verdade e liga a exigência. */
public interface DocumentosFiscaisDaViagem {

    /** Pendências de CT-e e MDF-e que impedem o início da viagem; lista vazia quando está tudo registrado. */
    List<String> pendenciasParaIniciar(Long idViagem);
}
