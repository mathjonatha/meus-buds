use b4_idioma::tr;
use super::pilha::Camada;
use super::Motor;
use crate::{arquivos, diario};
use b4_protocolo::{Ajustes, Comando, Confirmacao};

const ARQUIVO: &str = "original.json";

pub fn carrega() -> Option<Ajustes> {
    arquivos::le(ARQUIVO)
}

impl Motor {
    pub(super) fn guarda_original(&mut self) {
        if self.original.is_none() && self.estado.sincronizado && !self.envio.ocupado_por_ajuste() && !arquivos::existe(ARQUIVO) {
            diario::escreve("configuração original do fone guardada");
            arquivos::grava(ARQUIVO, &self.estado.ajustes);
            self.original = Some(self.estado.ajustes.clone());
        }
    }

    pub(super) fn desfaz_tudo(&mut self) {
        if !self.estado.sincronizado {
            return self.erro("desfazer", tr("O fone não está conectado."));
        }
        let Some(mut o) = self.original.clone() else {
            return self.erro("desfazer", tr("Ainda não há uma configuração original guardada."));
        };
        o.modo = self.estado.ajustes.modo;
        let cs = o.comandos_desde(&self.estado.ajustes);
        diario::escreve(&format!("desfazer tudo: {} comandos", cs.len()));
        self.perfis.desligou();
        self.memoria.pilha.esquece(Camada::Perfil);
        self.estado.ajustes.assume_silenciosos(&o);
        self.mudou = true;
        for c in cs {
            self.envia(c);
        }
        self.saida.sinal("aviso", serde_json::json!({ "texto": tr("Configuração original enviada ao fone.") }));
    }

    pub(super) fn restaura_fabrica(&mut self, texto: &str) {
        let Some(prova) = Confirmacao::digitada(texto) else {
            return self.erro("fabrica", tr("Digite RESTAURAR para confirmar."));
        };
        if !self.estado.sincronizado {
            return self.erro("fabrica", tr("O fone não está conectado."));
        }
        if self.estado.lugar_e.no_ouvido() || self.estado.lugar_d.no_ouvido() {
            return self.erro("fabrica", tr("Tire os fones do ouvido antes de restaurar."));
        }
        diario::escreve("restauração de fábrica pedida pelo usuário");
        self.envio.limpa();
        self.envia(Comando::RestauraFabrica(prova));
        self.saida.sinal("aviso", serde_json::json!({ "texto": tr("Restauração enviada. O fone vai desconectar; pareie de novo no Windows.") }));
    }
}
