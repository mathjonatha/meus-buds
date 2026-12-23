use super::{Cartao, Motor};
use crate::{arquivos, diario};
use b4_idioma::tr;
use b4_windows::sistema::nao_incomodar;
use semver::Version;
use serde::{Deserialize, Serialize};
use std::time::{Duration, Instant, SystemTime, UNIX_EPOCH};

const ARQUIVO: &str = "atualizacao.json";
const DEPOIS_DE_ABRIR: Duration = Duration::from_secs(60);
const ENTRE_BUSCAS: u64 = 12 * 60 * 60;
const DEPOIS_DE_FALHAR: Duration = Duration::from_secs(60 * 60);
const CALMA: Duration = Duration::from_secs(120);
const RECEM_ABERTO: Duration = Duration::from_secs(20);
const EM_DIA_POR: Duration = Duration::from_secs(6);
const TENTATIVAS: u8 = 2;

#[derive(Debug, Clone, PartialEq, Default, Serialize)]
#[serde(tag = "fase", rename_all = "snake_case")]
pub enum Atualizacao {
    #[default]
    Parada,
    Procurando,
    EmDia,
    Baixando { versao: String, porcento: u8 },
    Pronta { versao: String },
    Instalando,
    NoGithub { versao: String },
    Falhou { motivo: String },
}

#[derive(Debug, Clone, PartialEq)]
pub enum Achado {
    EmDia,
    Baixando { versao: String, porcento: u8 },
    Pronta { versao: String },
    SemChave { versao: String },
    SemInternet(String),
    Recusada(String),
    NaoInstalou(String),
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
struct Tentativa {
    versao: String,
    vezes: u8,
}

#[derive(Debug, Clone, PartialEq, Default, Serialize, Deserialize)]
#[serde(default)]
struct Memoria {
    ultima_busca: u64,
    avisada: String,
    recusada: String,
    tentativa: Option<Tentativa>,
}

impl Memoria {
    fn ao_abrir(&mut self, atual: &str) -> bool {
        let Some(t) = &self.tentativa else { return false };
        let falhou = nova(&t.versao, atual);
        if !falhou {
            self.tentativa = None;
        }
        !falhou
    }
    fn esgotou(&self, versao: &str) -> bool {
        self.recusada == versao || self.tentativa.as_ref().is_some_and(|t| t.versao == versao && t.vezes >= TENTATIVAS)
    }
    fn tenta(&mut self, versao: &str) {
        let vezes = self.tentativa.as_ref().filter(|t| t.versao == versao).map_or(0, |t| t.vezes);
        self.tentativa = Some(Tentativa { versao: versao.into(), vezes: vezes + 1 });
    }
    fn falta(&self, agora: u64) -> Duration {
        let passou = agora.saturating_sub(self.ultima_busca);
        let futuro = self.ultima_busca > agora;
        DEPOIS_DE_ABRIR.max(Duration::from_secs(if futuro { 0 } else { ENTRE_BUSCAS.saturating_sub(passou) }))
    }
}

pub fn nova(versao: &str, atual: &str) -> bool {
    matches!((Version::parse(versao), Version::parse(atual)), (Ok(v), Ok(a)) if v > a)
}

fn relogio() -> u64 {
    SystemTime::now().duration_since(UNIX_EPOCH).map_or(0, |d| d.as_secs())
}

pub struct Controle {
    pub situacao: Atualizacao,
    memoria: Memoria,
    abriu: Instant,
    procurar_em: Instant,
    esquecer_em: Option<Instant>,
    calma_desde: Option<Instant>,
    na_mao: bool,
    acabou_de_atualizar: bool,
}

impl Controle {
    pub fn novo() -> Self {
        let mut memoria: Memoria = arquivos::le(ARQUIVO).unwrap_or_default();
        let acabou_de_atualizar = memoria.ao_abrir(crate::VERSAO);
        if acabou_de_atualizar {
            arquivos::grava(ARQUIVO, &memoria);
        }
        let abriu = Instant::now();
        let procurar_em = abriu + memoria.falta(relogio());
        Self { situacao: Atualizacao::default(), memoria, abriu, procurar_em, esquecer_em: None, calma_desde: None, na_mao: false, acabou_de_atualizar }
    }

    fn parado(&self) -> bool {
        matches!(self.situacao, Atualizacao::Parada | Atualizacao::EmDia | Atualizacao::Falhou { .. } | Atualizacao::NoGithub { .. })
    }

    fn calmo(&mut self, pode: bool, agora: Instant) -> bool {
        if !pode {
            self.calma_desde = None;
            return false;
        }
        let desde = *self.calma_desde.get_or_insert(agora);
        agora - self.abriu < RECEM_ABERTO || agora - desde >= CALMA
    }
}

impl Motor {
    pub(super) fn tique_atualizacao(&mut self, agora: Instant) {
        if std::mem::take(&mut self.atualizacao.acabou_de_atualizar) {
            diario::escreve(&format!("atualizado para {}", crate::VERSAO));
            self.saida.cartao(&Cartao::Atualizado { versao: crate::VERSAO.into() }, &self.config);
        }
        if self.atualizacao.esquecer_em.is_some_and(|t| agora >= t) {
            self.atualizacao.esquecer_em = None;
            if self.atualizacao.situacao == Atualizacao::EmDia {
                self.situacao_da_atualizacao(Atualizacao::Parada);
            }
        }
        if !self.config.atualizar_sozinho {
            return;
        }
        if self.atualizacao.parado() && agora >= self.atualizacao.procurar_em {
            self.procura_atualizacao(false);
        }
        if let Atualizacao::Pronta { versao } = &self.atualizacao.situacao {
            let versao = versao.clone();
            let pode = !self.conexao.ligado
                && !self.ouvir.ativa()
                && self.proximidade.conectando_ate.is_none()
                && !self.saida.janela_aberta()
                && !nao_incomodar();
            if self.atualizacao.calmo(pode, agora) && !self.atualizacao.memoria.esgotou(&versao) {
                diario::escreve("momento calmo: instalando a atualização");
                self.instala_atualizacao(&versao);
            }
        }
    }

    pub(super) fn verifica_atualizacao(&mut self) {
        if self.atualizacao.parado() {
            self.procura_atualizacao(true);
        }
    }

    pub(super) fn atualiza_agora(&mut self) {
        if let Atualizacao::Pronta { versao } = &self.atualizacao.situacao {
            let versao = versao.clone();
            self.instala_atualizacao(&versao);
        }
    }

    fn procura_atualizacao(&mut self, na_mao: bool) {
        self.atualizacao.na_mao = na_mao;
        self.atualizacao.procurar_em = Instant::now() + Duration::from_secs(ENTRE_BUSCAS);
        self.situacao_da_atualizacao(Atualizacao::Procurando);
        self.saida.procura_atualizacao();
    }

    fn instala_atualizacao(&mut self, versao: &str) {
        self.atualizacao.memoria.tenta(versao);
        self.lembra_atualizacao();
        self.situacao_da_atualizacao(Atualizacao::Instalando);
        self.saida.instala_atualizacao();
    }

    fn situacao_da_atualizacao(&mut self, s: Atualizacao) {
        self.atualizacao.situacao = s;
        self.mudou = true;
    }

    fn lembra_atualizacao(&self) {
        arquivos::grava(ARQUIVO, &self.atualizacao.memoria);
    }

    pub(super) fn achou_atualizacao(&mut self, a: Achado) {
        let na_mao = self.atualizacao.na_mao;
        let buscando = matches!(self.atualizacao.situacao, Atualizacao::Procurando | Atualizacao::Baixando { .. });
        if buscando && matches!(a, Achado::EmDia | Achado::Pronta { .. } | Achado::SemChave { .. }) {
            self.atualizacao.memoria.ultima_busca = relogio();
            self.lembra_atualizacao();
        }
        match a {
            Achado::EmDia => {
                self.atualizacao.esquecer_em = Some(Instant::now() + EM_DIA_POR);
                self.situacao_da_atualizacao(Atualizacao::EmDia);
            }
            Achado::Baixando { versao, porcento } => self.situacao_da_atualizacao(Atualizacao::Baixando { versao, porcento }),
            Achado::Pronta { versao } if self.atualizacao.memoria.esgotou(&versao) => self.situacao_da_atualizacao(Atualizacao::NoGithub { versao }),
            Achado::Pronta { versao } => {
                self.situacao_da_atualizacao(Atualizacao::Pronta { versao: versao.clone() });
                if self.atualizacao.memoria.avisada != versao {
                    self.atualizacao.memoria.avisada.clone_from(&versao);
                    self.lembra_atualizacao();
                    if !na_mao {
                        self.saida.cartao(&Cartao::Atualizacao { versao }, &self.config);
                    }
                }
            }
            Achado::SemChave { versao } => self.situacao_da_atualizacao(Atualizacao::NoGithub { versao }),
            Achado::SemInternet(e) => {
                diario::escreve(&format!("atualização: {e}"));
                self.atualizacao.procurar_em = Instant::now() + DEPOIS_DE_FALHAR;
                self.falhou_atualizacao(na_mao, tr("Não consegui procurar agora. Confira a internet e tente de novo."));
            }
            Achado::Recusada(e) => {
                diario::escreve(&format!("atualização recusada: {e}"));
                self.falhou_atualizacao(na_mao, tr("O arquivo baixado não passou na conferência e foi descartado."));
            }
            Achado::NaoInstalou(e) => {
                diario::escreve(&format!("a atualização não foi instalada: {e}"));
                let versao = self.atualizacao.memoria.tentativa.as_ref().map(|t| t.versao.clone()).unwrap_or_default();
                self.situacao_da_atualizacao(Atualizacao::NoGithub { versao });
                self.erro("atualizacao", tr("A atualização não foi instalada."));
            }
        }
    }

    fn falhou_atualizacao(&mut self, na_mao: bool, motivo: &str) {
        if na_mao {
            self.situacao_da_atualizacao(Atualizacao::Falhou { motivo: motivo.into() });
            self.erro("atualizacao", motivo);
        } else {
            self.situacao_da_atualizacao(Atualizacao::Parada);
        }
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    #[test]
    fn compara_versoes() {
        assert!(nova("0.1.10", "0.1.9"));
        assert!(nova("0.1.4", "0.1.4-teste.1"));
        assert!(!nova("0.1.4", "0.1.4"));
        assert!(!nova("0.1.3", "0.1.4"));
        assert!(!nova("abc", "0.1.4"));
    }

    #[test]
    fn doze_horas_entre_buscas() {
        let m = |ultima_busca| Memoria { ultima_busca, ..Default::default() };
        assert_eq!(m(0).falta(1_000_000), DEPOIS_DE_ABRIR);
        assert_eq!(m(1_000_000).falta(1_003_600), Duration::from_secs(11 * 3600));
        assert_eq!(m(2_000_000).falta(1_000_000), DEPOIS_DE_ABRIR, "relógio voltou");
    }

    #[test]
    fn duas_falhas_param_e_sucesso_limpa() {
        let mut m = Memoria::default();
        m.tenta("0.1.5");
        assert!(!m.ao_abrir("0.1.4") && !m.esgotou("0.1.5"));
        m.tenta("0.1.5");
        assert!(!m.ao_abrir("0.1.4") && m.esgotou("0.1.5"));
        assert!(!m.esgotou("0.1.6"), "a próxima versão pode");
        assert!(m.ao_abrir("0.1.5") && m.tentativa.is_none());
    }

    #[test]
    fn so_instala_depois_de_dois_minutos_de_calma() {
        let mut c = Controle::novo();
        c.abriu -= Duration::from_secs(60);
        let t = Instant::now();
        let s = |n| t + Duration::from_secs(n);
        assert!(!c.calmo(true, s(0)));
        assert!(!c.calmo(true, s(100)));
        assert!(!c.calmo(false, s(110)), "os fones chegaram");
        assert!(!c.calmo(true, s(130)));
        assert!(c.calmo(true, s(251)));
    }
}
