use b4_idioma::tr;
use super::Motor;
use b4_protocolo::{Comando, Consulta};
use b4_windows::{audio, bluetooth, midia::Tecla, sistema};
use serde_json::{json, Value};
use std::time::{Duration, Instant};

impl Motor {
    pub(super) fn age(&mut self, acao: &str) {
        let (nome, arg) = acao.split_once(':').unwrap_or((acao, ""));
        match nome {
            "nada" | "" => {}
            "ruido" => self.proximo_modo(),
            "modo" => self.usuario("modo", arg.parse::<u8>().map_or(Value::Null, |n| json!(n))),
            "conversa" => self.inverte("conversa"),
            "eq" => {
                let n = [0, 1, 2, 3, 4, 5].into_iter().find(|n| *n > self.estado.ajustes.eq).unwrap_or(0);
                self.usuario("eq", json!(n));
            }
            "tocar" => self.tecla(Tecla::TocarPausar),
            "proxima" => self.tecla(Tecla::Proxima),
            "anterior" => self.tecla(Tecla::Anterior),
            "microfone" => {
                if audio::alterna_microfone().is_some() {
                    self.confere_microfone();
                }
            }
            "ouvir" => self.ouve_microfone(match arg {
                "sim" => true,
                "nao" => false,
                _ => !self.ouvir.ativa(),
            }),
            "pausar_em" => self.marca_pausa(arg),
            "trazer" => self.traz_audio(),
            "conectar" => self.conecta(),
            "desconectar" => {
                if let Some(e) = self.conexao.endereco {
                    std::thread::spawn(move || {
                        b4_windows::inicia_com();
                        audio::desconecta(e)
                    });
                }
            }
            "agora_nao" => self.adia_convite(),
            "tentar" => self.tenta_agora(),
            "ligar_bluetooth" => {
                std::thread::spawn(|| {
                    b4_windows::inicia_com();
                    bluetooth::liga_bluetooth()
                });
                self.tenta_agora();
            }
            "pareamento" => self.envia(Comando::Pareamento),
            "buscar" => self.busca(arg),
            "parar_busca" => self.para_busca(),
            "encaixe" => self.envia(Comando::Encaixe(true)),
            "parar_encaixe" => self.envia(Comando::Encaixe(false)),
            "autoteste" => self.envia(Comando::Autoteste),
            "informacoes" => {
                use Consulta::*;
                for c in [Sku, Serie, Estojo, Ciclos, TipoBateria, Diagnostico] {
                    self.envia(Comando::Consulta(c));
                }
            }
            "testar_cabeca" => self.cabeca.testando_ate = Some(Instant::now() + Duration::from_secs(10)),
            "ensinar" => self.ensina(arg == "sim"),
            "esquecer_movimentos" => {
                self.config.eixo_sim = None;
                self.config.eixo_nao = None;
                self.config.salva();
                self.cabeca.desligou();
                self.mudou = true;
            }
            "centralizar" => self.centraliza_cabeca(),
            "perfil" => {
                let p = self.config.perfis.iter().find(|p| p.nome == arg).map(|p| p.nome.clone());
                self.perfis.fixo = p.is_some();
                self.troca_perfil(p);
            }
            "verificar_atualizacao" => self.verifica_atualizacao(),
            "atualizar" => self.atualiza_agora(),
            "painel" | "janela" | "sair" => self.saida.janela(nome),
            "ambiente" => self.ambiente(arg),
            "mistura" => self.toca_mistura(arg),
            "economia" => {
                if arg == "nao" {
                    self.adia_economia();
                }
            }
            "foco" => self.poe_foco(arg),
            "conversar" => self.conversa(false),
            "traduzir" => self.conversa(true),
            "estilo" => self.imita(arg),
            "classificar" => {
                if let Err(e) = self.classifica(arg, "", "voce") {
                    self.erro("classificar", &e);
                }
            }
            "gravar" => self.grava(),
            "transcrever" => self.pede_transcricao(arg),
            "resumir" => self.resume_gravacao(arg),
            "perguntar" => self.pergunta_a_gravacao(arg),
            "ouvir_resumo" => self.ouve_resumo(arg),
            "apagar_gravacao" => self.apaga_gravacao(arg),
            "baixar_transcricao" => self.baixa_transcricao(),
            "tirar_transcricao" => self.tira_transcricao(),
            "sugerir" => self.pede_sugestoes(),
            "sugestao" => self.decide_sugestao(arg),
            "desfazer_ia" => self.desfaz_a_ia(),
            "bloquear" => drop(sistema::bloqueia_tela()),
            "abrir" => {
                if !sistema::abre(arg) {
                    self.erro("abrir", tr("Não consegui abrir o programa escolhido."));
                }
            }
            "teclas" => {
                if !sistema::envia_combinacao(arg) {
                    self.erro("teclas", tr("Não reconheço essa combinação de teclas."));
                }
            }
            _ => self.erro("acao", &format!("ação desconhecida: {nome}")),
        }
    }

    fn usuario(&mut self, chave: &str, v: Value) {
        self.usuario_mudou(chave, &v);
        self.ajusta(chave, &v);
    }

    fn inverte(&mut self, chave: &str) {
        if let Some(b) = self.valor(chave).as_bool() {
            self.usuario(chave, json!(!b));
        }
    }

    fn tecla(&self, t: Tecla) {
        if let Some(m) = &self.midia {
            m.tecla(t);
        }
    }

    fn proximo_modo(&mut self) {
        let n = match self.estado.ajustes.modo {
            1 => 2,
            2 => 3,
            3 => 0,
            _ => 1,
        };
        self.usuario("modo", json!(n));
    }
}
