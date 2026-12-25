use super::*;
use b4_windows::midia::Tocando;
use serde_json::json;
use std::sync::mpsc::channel;

struct Mudo;

impl Saida for Mudo {
    fn visao(&self, _: &Visao) {}
    fn sinal(&self, _: &str, _: Value) {}
    fn cartao(&self, _: &Cartao, _: &Config) {}
    fn janela(&self, _: &str) {}
    fn modo_mudou(&self, _: u8, _: &Ajustes, _: &Config) {}
    fn microfone_mudou(&self, _: bool, _: &Config) {}
    fn procura_atualizacao(&self) {}
    fn instala_atualizacao(&self) {}
    fn janela_aberta(&self) -> bool {
        false
    }
    fn configurou(&self, _: &Config, _: &Config) {}
}

pub fn motor(config: Config) -> Motor {
    Motor::novo(Box::new(Mudo), channel().0, config)
}

fn com_fone() -> Motor {
    let mut m = motor(Config { ia_ativa: true, auto_conteudo: true, auto_so_musica: false, ..Config::default() });
    m.memoria = Default::default();
    m.estado.sincronizado = true;
    m.estado.lugar_e = b4_protocolo::Lugar::NoOuvido;
    m.estado.lugar_d = b4_protocolo::Lugar::NoOuvido;
    m.estado.ajustes = Ajustes { modo: 2, eq: 2, eq_bandas: Some([4, 0, 0, 0, 0, 0, 0, 0, -4]), nivel_anc: 1, acao_e: 2, acao_d: 2, toque_segurar: false, ..Default::default() };
    m
}

fn aceita(m: &mut Motor) {
    m.envio.limpa();
}

fn volta(m: &mut Motor) {
    for _ in 0..8 {
        aceita(m);
        m.tique_memoria();
    }
}

fn pede(m: &mut Motor, o: Ordem) -> Option<Result<Value, String>> {
    let (tx, rx) = channel();
    m.atende_ia(o, tx);
    aceita(m);
    m.responde_esperas(Instant::now());
    rx.try_recv().ok()
}

fn mapa(v: Value) -> serde_json::Map<String, Value> {
    v.as_object().cloned().unwrap()
}

fn passa(m: &mut Motor, segundos: u64) {
    let t = Instant::now() + Duration::from_secs(segundos);
    for i in 0..4 {
        m.tique_sintonia(t + Duration::from_secs(i * 3));
        aceita(m);
    }
}

#[test]
fn desligar_a_ia_devolve_fone_e_app_exatos() {
    let mut m = com_fone();
    let (fone, app) = (m.estado.ajustes.clone(), m.config.clone());
    let r = pede(&mut m, Ordem::Ajustar(mapa(json!({"modo": 1, "nivel_anc": 4, "eq_bandas": [6, 6, 6, 0, 0, 0, 0, 0, 0], "sirene": true}))));
    assert_eq!(r.unwrap().unwrap()["ajustes"]["modo"]["aceito"], true);
    pede(&mut m, Ordem::Configurar(mapa(json!({"tema": "light", "perfis": []}))));
    pede(&mut m, Ordem::Agir("conversa".into()));
    pede(&mut m, Ordem::Agir("eq".into()));
    pede(&mut m, Ordem::Agir("estilo:sony-xm5".into()));
    m.configura(json!({"ia_haste": "e"}));
    m.tique_ia();
    aceita(&mut m);
    assert_eq!((m.estado.ajustes.acao_e, m.config.segurar_e.as_str()), (5, "conversar"));
    m.configura(json!({"ia_ativa": false}));
    volta(&mut m);
    assert_eq!(m.estado.ajustes, fone);
    assert_eq!(m.config, Config { ia_ativa: false, ia_haste: "e".into(), ..app });
    assert!(m.memoria.vazia() && !m.memoria.devolver);
}

#[test]
fn mudar_logo_depois_de_desfazer_vale_e_ainda_volta_no_fim() {
    let mut m = com_fone();
    let (fone, app) = (m.estado.ajustes.clone(), m.config.clone());
    pede(&mut m, Ordem::Ajustar(mapa(json!({"nivel_anc": 4, "sirene": true}))));
    pede(&mut m, Ordem::Desfazer);
    pede(&mut m, Ordem::Ajustar(mapa(json!({"nivel_anc": 3}))));
    pede(&mut m, Ordem::Agir("conversa".into()));
    pede(&mut m, Ordem::Configurar(mapa(json!({"tema": "light"}))));
    volta(&mut m);
    assert_eq!((m.estado.ajustes.nivel_anc, m.estado.ajustes.sirene, m.config.tema.as_str()), (3, false, "light"));
    m.configura(json!({"ia_ativa": false}));
    volta(&mut m);
    assert_eq!((m.estado.ajustes.clone(), m.config.clone()), (fone, Config { ia_ativa: false, ..app }));
}

#[test]
fn a_haste_volta_mesmo_trocada_sem_o_fone_e_sobrevive_ao_desfazer() {
    let mut m = com_fone();
    m.configura(json!({"ia_haste": "e"}));
    m.tique_ia();
    aceita(&mut m);
    pede(&mut m, Ordem::Desfazer);
    volta(&mut m);
    m.tique_ia();
    aceita(&mut m);
    assert_eq!((m.estado.ajustes.acao_e, m.config.segurar_e.as_str()), (5, "conversar"));
    m.estado.sincronizado = false;
    m.configura(json!({"ia_haste": "nenhuma"}));
    m.estado.sincronizado = true;
    m.tique_ia();
    assert_eq!((m.estado.ajustes.acao_e, m.config.segurar_e.as_str()), (2, "microfone"));
}

#[test]
fn aviso_so_do_que_precisa_da_pessoa() {
    let a = |e: &str, t: Option<&str>| AvisoDeFora { evento: e.into(), sessao: Some("s".into()), pasta: "p".into(), tipo: t.map(Into::into) };
    let conta = |x: Vec<AvisoDeFora>| {
        let mut m = com_fone();
        m.config.ia_avisos = true;
        x.into_iter().filter(|x| { m.fila = Default::default(); m.de_fora(x.clone()); m.fila.solta(Instant::now()).is_some() }).count()
    };
    assert_eq!(conta(vec![a("Notification", Some("permission_prompt")), a("Stop", None)]), 2);
    assert_eq!(conta(vec![a("Notification", Some("idle_prompt")), a("Notification", Some("auth_success")), a("UserPromptSubmit", None), a("Stop", None)]), 0, "a tarefa curta também não avisa");
}

#[test]
fn a_curva_diz_se_e_da_ia_ou_da_pessoa() {
    let mut m = com_fone();
    assert!(m.dono_da_curva().is_none());
    pede(&mut m, Ordem::Ajustar(mapa(json!({"eq_bandas": [1, 0, 0, 0, 0, 0, 0, 0, 0]}))));
    assert_eq!(m.dono_da_curva(), Some("ia"));
    m.atende(Pedido::Ajustar("eq_bandas".into(), json!([2, 0, 0, 0, 0, 0, 0, 0, 0])));
    aceita(&mut m);
    assert!(m.dono_da_curva().is_none());
    toca(&mut m, "rock");
    passa(&mut m, 0);
    assert_eq!(m.dono_da_curva(), Some("ia"));
    m.config.auto_conteudo = false;
    for (a, dono) in [("estilo:sony-xm5", Some("estilo")), ("estilo:", None)] {
        m.atende(Pedido::Agir(a.into()));
        aceita(&mut m);
        assert_eq!(m.dono_da_curva(), dono, "{a}");
    }
    pede(&mut m, Ordem::Agir("estilo:sony-xm5".into()));
    assert_eq!(m.dono_da_curva(), Some("ia"));
}

#[test]
fn parar_de_imitar_volta_ao_som_de_antes() {
    for (eq, bandas) in [(2, Some([4, 0, 0, 0, 0, 0, 0, 0, -4])), (7, Some([1, 2, 3, 0, 0, 0, 0, 0, 0]))] {
        let mut m = com_fone();
        (m.estado.ajustes.eq, m.estado.ajustes.eq_bandas) = (eq, bandas);
        for a in ["estilo:sony-xm5", "estilo:ie-200", "estilo:"] {
            m.atende(Pedido::Agir(a.into()));
            aceita(&mut m);
        }
        assert_eq!((m.estado.ajustes.eq, m.estado.ajustes.eq_bandas), (eq, bandas));
    }
    let mut m = com_fone();
    m.atende(Pedido::Agir("estilo:sony-xm5".into()));
    m.memoria.sem_estilo = None;
    m.memoria.ajustes = [("eq".into(), json!(2))].into();
    m.atende(Pedido::Agir("estilo:".into()));
    assert_eq!(m.estado.ajustes.eq, 2, "quem já imitava na versão de teste anterior também volta");
}

#[test]
fn imitar_funciona_sem_ia_e_fica_quando_ela_desliga() {
    let xm5 = crate::ia::ESTILOS.iter().find(|e| e.id == "sony-xm5").map(|e| e.curva);
    let mut m = com_fone();
    m.atende(Pedido::Agir("estilo:sony-xm5".into()));
    aceita(&mut m);
    m.configura(json!({"ia_ativa": false}));
    volta(&mut m);
    assert_eq!((m.estado.ajustes.eq_bandas, m.estilo_agora()), (xm5, Some("sony-xm5")), "escolha da pessoa não é da IA");
    m.atende(Pedido::Agir("estilo:ie-200".into()));
    aceita(&mut m);
    m.atende(Pedido::Agir("estilo:".into()));
    assert_eq!((m.estado.ajustes.eq, m.memoria.vazia()), (2, true));
    let mut m = com_fone();
    m.atende(Pedido::Agir("estilo:sony-xm5".into()));
    aceita(&mut m);
    pede(&mut m, Ordem::Agir("estilo:ie-200".into()));
    m.configura(json!({"ia_ativa": false}));
    volta(&mut m);
    assert_eq!(m.estado.ajustes.eq_bandas, xm5, "o que a IA imitou volta ao que a pessoa imitava");
    m.atende(Pedido::Agir("estilo:".into()));
    assert_eq!(m.estado.ajustes.eq, 2);
}

#[test]
fn quem_ja_imitava_com_a_curva_antiga_continua_e_tem_volta() {
    let mut m = com_fone();
    (m.estado.ajustes.eq, m.estado.ajustes.eq_bandas) = (7, Some([-3, 0, 1, 1, -2, 1, -1, -2, -1]));
    m.memoria.sem_estilo = Some((json!(2), Value::Null));
    assert_eq!(m.estilo_agora(), Some("sony-xm5"));
    m.atende(Pedido::Agir("estilo:".into()));
    assert_eq!(m.estado.ajustes.eq, 2);
}

#[test]
fn imitar_por_baixo_do_som_inteligente() {
    let mut m = sem_ia("");
    m.atende(Pedido::Agir("estilo:sony-xm5".into()));
    aceita(&mut m);
    toca(&mut m, "rock");
    passa(&mut m, 0);
    assert_eq!((m.dono_da_curva(), m.estilo_agora()), (Some("auto"), Some("sony-xm5")));
    let rock = m.estado.ajustes.eq_bandas;
    m.atende(Pedido::Agir("estilo:".into()));
    assert_eq!((m.estado.ajustes.eq_bandas, m.estilo_agora()), (rock, None), "a música continua com a curva dela");
    m.configura(json!({"auto_conteudo": false}));
    passa(&mut m, 200);
    assert_eq!(m.estado.ajustes.eq, 2);
}

#[test]
fn sem_o_fone_a_volta_espera_ele_chegar() {
    let mut m = com_fone();
    let fone = m.estado.ajustes.clone();
    pede(&mut m, Ordem::Ajustar(mapa(json!({"modo": 1, "nivel_anc": 4}))));
    m.estado.sincronizado = false;
    m.configura(json!({"ia_ativa": false}));
    volta(&mut m);
    assert!(m.memoria.devolver);
    m.estado.sincronizado = true;
    volta(&mut m);
    assert_eq!(m.estado.ajustes, fone);
}

#[test]
fn o_modo_que_exige_ouvido_espera_e_o_resto_volta_logo() {
    let mut m = com_fone();
    m.estado.ajustes.modo = 1;
    pede(&mut m, Ordem::Ajustar(mapa(json!({"modo": 2, "nivel_anc": 4}))));
    m.estado.lugar_e = b4_protocolo::Lugar::Fora;
    m.estado.lugar_d = b4_protocolo::Lugar::Fora;
    m.configura(json!({"ia_ativa": false}));
    volta(&mut m);
    assert_eq!((m.estado.ajustes.nivel_anc, m.estado.ajustes.modo, m.memoria.devolver), (1, 2, true));
    m.estado.lugar_e = b4_protocolo::Lugar::NoOuvido;
    m.estado.lugar_d = b4_protocolo::Lugar::NoOuvido;
    volta(&mut m);
    assert_eq!((m.estado.ajustes.modo, m.memoria.devolver), (1, false));
}

#[test]
fn mexer_a_mao_durante_a_volta_vale_mais() {
    let mut m = com_fone();
    pede(&mut m, Ordem::Ajustar(mapa(json!({"nivel_anc": 4, "sirene": true}))));
    m.estado.sincronizado = false;
    m.configura(json!({"ia_ativa": false}));
    m.estado.sincronizado = true;
    m.atende(Pedido::Ajustar("nivel_anc".into(), json!(3)));
    volta(&mut m);
    assert_eq!((m.estado.ajustes.nivel_anc, m.estado.ajustes.sirene), (3, false));
}

fn toca(m: &mut Motor, categoria: &str) {
    m.som.tocando = Some(Tocando { titulo: categoria.into(), tocando: true, ..Default::default() });
    m.conteudo.achado = Some(Reconhecido::novo(categoria, "", "teste"));
}

#[test]
fn o_som_segue_a_musica_e_volta_ao_que_era() {
    let mut m = com_fone();
    let fone = m.estado.ajustes.clone();
    toca(&mut m, "rock");
    passa(&mut m, 0);
    assert_eq!((m.estado.ajustes.eq, m.estado.ajustes.eq_bandas), (7, Some([3, 4, 2, 0, -1, 1, 3, 4, 3])));
    toca(&mut m, "filme");
    passa(&mut m, 20);
    assert!(m.estado.ajustes.baixa_latencia);
    toca(&mut m, "outro");
    passa(&mut m, 40);
    assert_eq!(m.estado.ajustes, fone);
    assert!(m.memoria.vazia());
}

fn sem_ia(reserva: &str) -> Motor {
    let mut m = com_fone();
    m.config = Config { auto_conteudo: true, auto_reserva: reserva.into(), eq_salvos: vec![crate::config::EqSalvo { nome: "Minha".into(), bandas: [2; 9] }], ..Config::default() };
    m
}

#[test]
fn escolher_outra_reserva_vale_na_hora_mesmo_depois_da_mao() {
    let mut m = sem_ia("eq:1");
    passa(&mut m, 0);
    m.atende(Pedido::Ajustar("eq".into(), json!(3)));
    aceita(&mut m);
    passa(&mut m, 20);
    assert_eq!(m.estado.ajustes.eq, 3, "a mão vale");
    m.configura(json!({"auto_reserva": "eq:2"}));
    passa(&mut m, 40);
    assert_eq!(m.estado.ajustes.eq, 2);
}

#[test]
fn sem_ia_a_musica_muda_e_o_resto_usa_a_reserva() {
    let mut m = sem_ia("eq:1");
    let fone = m.estado.ajustes.clone();
    passa(&mut m, 0);
    assert_eq!((m.estado.ajustes.eq, m.dono_da_curva()), (1, None), "sem nada tocando, a reserva");
    toca(&mut m, "rock");
    passa(&mut m, 20);
    assert_eq!((m.estado.ajustes.eq_bandas, m.dono_da_curva()), (Some([3, 4, 2, 0, -1, 1, 3, 4, 3]), Some("auto")));
    for (i, c) in ["filme", "voz", "outro"].iter().enumerate() {
        toca(&mut m, "rock");
        passa(&mut m, 40 + i as u64 * 40);
        toca(&mut m, c);
        passa(&mut m, 60 + i as u64 * 40);
        assert_eq!((m.estado.ajustes.eq, m.estado.ajustes.baixa_latencia), (1, false), "{c}");
    }
    toca(&mut m, "rock");
    m.som.em_uso = crate::ia::janela::EmUso { jogo: true, ..Default::default() };
    passa(&mut m, 200);
    assert_eq!(m.estado.ajustes.eq, 1, "jogo");
    m.configura(json!({"auto_conteudo": false}));
    passa(&mut m, 240);
    assert_eq!(m.estado.ajustes, fone);
    assert!(m.memoria.vazia());
}

#[test]
fn reserva_salva_vazia_ou_apagada() {
    let mut m = sem_ia("curva:Minha");
    passa(&mut m, 0);
    assert_eq!(m.estado.ajustes.eq_bandas, Some([2; 9]));
    for r in ["", "curva:Apagada", "eq:9", "lixo"] {
        let mut m = sem_ia(r);
        let fone = m.estado.ajustes.clone();
        toca(&mut m, "outro");
        passa(&mut m, 0);
        assert_eq!(m.estado.ajustes, fone, "{r}");
    }
}

#[test]
fn reabrir_o_app_sem_ia_nao_desfaz_o_som_automatico() {
    let mut m = sem_ia("eq:1");
    passa(&mut m, 0);
    m.tique_ia();
    assert!(!m.memoria.devolver && m.memoria.pilha.tem(pilha::Camada::Automatico) && !m.situacao_da_ia().mudou);
}

#[test]
fn jogo_em_uso_vale_mais_que_a_musica() {
    let mut m = com_fone();
    toca(&mut m, "rock");
    m.som.em_uso = crate::ia::janela::EmUso { jogo: true, ..Default::default() };
    passa(&mut m, 0);
    assert_eq!(m.situacao_da_ia().som.as_deref(), Some("jogo"));
    m.som.em_uso = Default::default();
    passa(&mut m, 20);
    assert_eq!(m.situacao_da_ia().som.as_deref(), Some("rock"));
}

#[test]
fn a_ia_nao_grava_nem_le_gravacoes_sem_permissao() {
    for a in ["gravar", "apagar_gravacao:1", "baixar_transcricao", "perguntar:1:x"] {
        assert!(!crate::ia::acao_livre(a), "{a}");
    }
    let mut m = com_fone();
    m.config.ia_ativa = false;
    m.atende(Pedido::Agir("gravar".into()));
    assert!(m.situacao_do_gravador().gravando.is_none());
}

#[test]
fn mudou_a_mao_fica_ate_trocar_o_tipo() {
    let mut m = com_fone();
    toca(&mut m, "rock");
    passa(&mut m, 0);
    m.atende(Pedido::Ajustar("eq".into(), json!(5)));
    passa(&mut m, 20);
    assert_eq!(m.estado.ajustes.eq, 5);
    toca(&mut m, "jazz");
    passa(&mut m, 40);
    assert_eq!(m.estado.ajustes.eq, 7);
    m.som.tocando = None;
    m.conteudo.achado = None;
    passa(&mut m, 200);
    assert_eq!(m.estado.ajustes.eq, 5, "volta para a escolha da pessoa");
}

#[test]
fn perfil_manda_mais_e_desligar_no_meio_devolve() {
    let mut m = com_fone();
    let fone = m.estado.ajustes.clone();
    m.config.perfis[1].ajustes = mapa(json!({"eq": 4}));
    toca(&mut m, "rock");
    passa(&mut m, 0);
    m.troca_perfil(Some("Música".into()));
    aceita(&mut m);
    passa(&mut m, 20);
    assert_eq!(m.estado.ajustes.eq, 4);
    m.troca_perfil(None);
    aceita(&mut m);
    passa(&mut m, 40);
    assert_eq!(m.estado.ajustes.eq, 7);
    m.configura(json!({"ia_ativa": false, "auto_conteudo": false}));
    volta(&mut m);
    passa(&mut m, 60);
    assert_eq!(m.estado.ajustes, fone);
}

fn economizando(menor: u8) -> Motor {
    let mut m = com_fone();
    m.config = Config { economia_ligada: true, perfis: m.config.perfis.clone(), ..Config::default() };
    m.estado.ajustes = Ajustes { modo: 1, conversa: true, volume_adaptativo: true, sirene: true, ..Default::default() };
    (m.estado.bateria_e, m.estado.bateria_d) = (Some(menor), Some(80));
    m
}

fn passa_a_economia(m: &mut Motor, segundos: u64) {
    m.tique_economia(m.inicio + Duration::from_secs(segundos));
    aceita(m);
}

#[test]
fn economia_desliga_o_que_gasta_e_devolve_tudo() {
    let mut m = economizando(20);
    let fone = m.estado.ajustes.clone();
    passa_a_economia(&mut m, 0);
    assert_eq!(m.estado.ajustes, fone, "espera dez segundos");
    assert!(!m.regras.avisou_bateria);
    passa_a_economia(&mut m, 10);
    assert_eq!(m.estado.ajustes, Ajustes { modo: 0, conversa: false, volume_adaptativo: false, ..fone.clone() }, "sirenes ficam");
    assert_eq!(m.frase_da_economia().unwrap(), "Economia ligada. Desligado: Controle de ruído, Detectar minha voz, Volume adaptativo");
    assert!(m.regras.avisou_bateria, "um cartão só");
    m.troca_perfil(Some("Música".into()));
    aceita(&mut m);
    assert_eq!(m.estado.ajustes.modo, 0, "vale mais que o perfil");
    m.troca_perfil(None);
    aceita(&mut m);
    m.estado.bateria_e = Some(31);
    passa_a_economia(&mut m, 60);
    assert_eq!(m.estado.ajustes, fone);
    assert!(m.memoria.vazia());
}

#[test]
fn economia_respeita_a_mao_e_o_desligar_por_agora() {
    let mut m = economizando(15);
    passa_a_economia(&mut m, 0);
    passa_a_economia(&mut m, 10);
    m.atende(Pedido::Ajustar("modo".into(), json!(2)));
    aceita(&mut m);
    for t in 11..20 {
        passa_a_economia(&mut m, t);
    }
    assert_eq!((m.estado.ajustes.modo, m.estado.ajustes.conversa), (2, false));
    m.configura(json!({"economia_itens": ["ruido", "voz", "sirene"]}));
    aceita(&mut m);
    assert_eq!((m.estado.ajustes.modo, m.estado.ajustes.sirene, m.estado.ajustes.volume_adaptativo), (2, false, true));
    m.atende(Pedido::Agir("economia:nao".into()));
    aceita(&mut m);
    assert_eq!((m.estado.ajustes.modo, m.estado.ajustes.conversa, m.estado.ajustes.sirene), (2, true, true));
    for t in 30..60 {
        passa_a_economia(&mut m, t);
    }
    assert!(!m.memoria.economia.ativa && m.estado.ajustes.conversa);
}

#[test]
fn economia_continua_quando_o_fone_volta_e_o_app_reabre() {
    let mut m = economizando(12);
    let fone = m.estado.ajustes.clone();
    passa_a_economia(&mut m, 0);
    passa_a_economia(&mut m, 10);
    m.estado.sincronizado = false;
    m.pilha_sem_fone();
    let guardada = json!(m.memoria);
    let mut m = economizando(12);
    m.memoria = serde_json::from_value(guardada).unwrap();
    m.estado.ajustes = Ajustes { modo: 0, conversa: false, volume_adaptativo: false, ..fone.clone() };
    pilha_ate_assentar(&mut m);
    passa_a_economia(&mut m, 5);
    assert!(m.memoria.economia.ativa && !m.estado.ajustes.conversa);
    m.estado.bateria_e = Some(90);
    passa_a_economia(&mut m, 6);
    assert_eq!(m.estado.ajustes, fone);
}

#[test]
fn economia_poupa_o_sensor_sem_mudar_a_preferencia() {
    let mut m = economizando(12);
    m.config.postura = true;
    passa_a_economia(&mut m, 0);
    assert!(!m.poupa_sensor());
    passa_a_economia(&mut m, 10);
    assert!(m.poupa_sensor() && m.config.postura);
    assert!(m.frase_da_economia().unwrap().ends_with("Gestos de cabeça e postura"));
}

fn pilha_ate_assentar(m: &mut Motor) {
    for _ in 0..4 {
        aceita(m);
        m.tique_pilha();
    }
}

#[test]
fn perfil_com_o_fone_caindo_no_meio_ainda_volta_ao_que_era() {
    let mut m = com_fone();
    let fone = m.estado.ajustes.clone();
    m.config.auto_conteudo = false;
    m.config.perfis[1].ajustes = mapa(json!({"modo": 1, "sirene": true, "nivel_anc": 1}));
    m.troca_perfil(Some("Música".into()));
    assert_eq!((m.estado.ajustes.modo, m.estado.ajustes.sirene), (1, true));
    m.perfis.desligou();
    m.estado.sincronizado = false;
    m.pilha_sem_fone();
    aceita(&mut m);
    assert!(m.memoria.pilha.falta());
    m.estado.sincronizado = true;
    pilha_ate_assentar(&mut m);
    assert_eq!(m.estado.ajustes, fone);
    assert!(m.memoria.vazia());
}

#[test]
fn perfil_que_nao_volta_deixa_tudo_como_esta() {
    let mut m = com_fone();
    m.config.auto_conteudo = false;
    m.config.perfis_voltam = false;
    m.config.perfis[1].ajustes = mapa(json!({"modo": 1}));
    m.troca_perfil(Some("Música".into()));
    aceita(&mut m);
    m.troca_perfil(None);
    assert_eq!((m.estado.ajustes.modo, m.memoria.pilha.vazia()), (1, true));
}

#[test]
fn ajustes_deste_computador_ficam_por_baixo_do_perfil_e_da_musica() {
    let mut m = com_fone();
    m.config.perfis[1].ajustes = mapa(json!({"modo": 2}));
    m.configura(json!({"daqui_ligado": true, "daqui_eq": 3}));
    aceita(&mut m);
    assert_eq!(m.estado.ajustes.eq, 3);
    toca(&mut m, "rock");
    passa(&mut m, 0);
    m.configura(json!({"daqui_eq": 5}));
    aceita(&mut m);
    assert_eq!(m.estado.ajustes.eq, 7, "a música continua com a curva dela");
    m.troca_perfil(Some("Música".into()));
    aceita(&mut m);
    m.configura(json!({"daqui_modo": 1}));
    aceita(&mut m);
    assert_eq!((m.estado.ajustes.modo, m.estado.ajustes.eq), (2, 5), "o perfil segura até o que já estava igual");
    m.troca_perfil(None);
    assert_eq!(m.estado.ajustes.modo, 1);
}

#[test]
fn o_fone_recusou_e_a_pilha_nao_acha_que_foi_a_pessoa() {
    let mut m = com_fone();
    m.config.auto_conteudo = false;
    m.config.perfis[1].ajustes = mapa(json!({"nivel_anc": 4}));
    m.troca_perfil(Some("Música".into()));
    m.estado.ajustes.nivel_anc = 1;
    pilha_ate_assentar(&mut m);
    m.config.perfis[1].ajustes = mapa(json!({"nivel_anc": 3}));
    m.troca_perfil(Some("Música".into()));
    aceita(&mut m);
    assert_eq!(m.estado.ajustes.nivel_anc, 3);
    m.troca_perfil(None);
    assert_eq!(m.estado.ajustes.nivel_anc, 1);
}

#[test]
fn foco_liga_anc_e_no_fim_tudo_volta() {
    let mut m = com_fone();
    let fone = m.estado.ajustes.clone();
    m.atende(Pedido::Agir("foco:25".into()));
    passa(&mut m, 0);
    assert_eq!((m.estado.ajustes.modo, m.estado.ajustes.eq), (1, 7));
    m.tique_foco(Instant::now() + Duration::from_secs(25 * 60 + 1));
    passa(&mut m, 20);
    assert_eq!(m.estado.ajustes, fone);
}

#[test]
fn sugestao_so_muda_depois_do_sim() {
    let mut m = com_fone();
    let s = |t: &str| Sugestao { texto: t.into(), ajustes: mapa(json!({"nivel_anc": 3})), preferencias: Default::default() };
    pede(&mut m, Ordem::Sugerir(s("a")));
    pede(&mut m, Ordem::Sugerir(s("b")));
    assert_eq!(m.estado.ajustes.nivel_anc, 1);
    m.atende(Pedido::Agir("sugestao:0:nao".into()));
    assert_eq!(m.estado.ajustes.nivel_anc, 1);
    m.atende(Pedido::Agir("sugestao:0:sim".into()));
    assert_eq!((m.estado.ajustes.nivel_anc, m.situacao_da_ia().sugestoes.len()), (3, 0));
}

#[test]
fn desligada_recusa_ordens_e_nao_mexe_em_nada() {
    let mut m = com_fone();
    (m.config.ia_ativa, m.config.auto_conteudo) = (false, false);
    let antes = m.estado.ajustes.clone();
    assert!(pede(&mut m, Ordem::Ajustar(mapa(json!({"modo": 1})))).unwrap().is_err());
    m.atende(Pedido::Agir("foco:25".into()));
    toca(&mut m, "rock");
    passa(&mut m, 0);
    assert_eq!(m.estado.ajustes, antes);
}

struct DoTeste(std::sync::Mutex<Sender<(Ordem, ia::Resposta)>>, std::sync::Arc<std::sync::Mutex<Visao>>);

impl crate::ia::ponte::Acesso for DoTeste {
    fn visao(&self) -> Option<Visao> {
        Some(self.1.lock().unwrap().clone())
    }
    fn ordena(&self, o: Ordem) -> Result<Value, String> {
        let (tx, rx) = channel();
        self.0.lock().unwrap().send((o, tx)).unwrap();
        rx.recv_timeout(Duration::from_secs(5)).unwrap()
    }
}

#[test]
#[ignore = "fica no ar para um modelo de verdade usar, com um fone simulado"]
fn serve_um_fone_simulado() {
    let mut m = com_fone();
    (m.estado.bateria_e, m.estado.bateria_d) = (Some(82), Some(79));
    let (tx, rx) = channel();
    let v = std::sync::Arc::new(std::sync::Mutex::new(m.visao()));
    let (avisa, avisos) = channel();
    assert!(crate::ia::ponte::testes::atende_em("MeusBudsEnsaio", std::sync::Arc::new(DoTeste(tx.into(), v.clone())), move |a| drop(avisa.send(a))));
    let ate = Instant::now() + Duration::from_secs(50);
    while Instant::now() < ate {
        if let Ok((o, tx)) = rx.recv_timeout(Duration::from_millis(50)) {
            println!("ordem: {o:?}");
            m.atende_ia(o, tx);
            aceita(&mut m);
            m.responde_esperas(Instant::now());
        }
        if let Ok(a) = avisos.try_recv() {
            println!("aviso: {a:?}");
        }
        *v.lock().unwrap() = m.visao();
    }
    println!("fim: modo {} curva {:?} perfis {:?}", m.estado.ajustes.modo, m.estado.ajustes.eq_bandas, m.config.perfis.iter().map(|p| &p.nome).collect::<Vec<_>>());
}
