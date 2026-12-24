#[derive(Debug, Default, PartialEq)]
pub struct Pedido {
    pub atualiza: bool,
    pub silencioso: bool,
    pub volta: Vec<String>,
}

impl Pedido {
    pub fn le(args: &[String]) -> Self {
        let mut p = Self::default();
        let mut it = args.iter();
        while let Some(a) = it.next() {
            match a.to_ascii_uppercase().as_str() {
                "/UPDATE" => p.atualiza = true,
                "/S" => p.silencioso = true,
                "/ARGS" => {
                    p.volta = it.cloned().collect();
                    break;
                }
                _ => {}
            }
        }
        p
    }

    pub fn discreto(&self) -> bool {
        self.volta.iter().any(|a| a == "--bandeja")
    }
}

#[cfg(test)]
mod testes {
    use super::*;

    fn le(linha: &str) -> Pedido {
        Pedido::le(&linha.split_whitespace().map(String::from).collect::<Vec<_>>())
    }

    #[test]
    fn sem_nada_e_a_primeira_instalacao() {
        assert_eq!(le(""), Pedido::default());
        assert!(!le("").discreto());
    }

    #[test]
    fn entende_o_pedido_do_atualizador_do_app() {
        let p = le("/P /UPDATE /R /ARGS --bandeja");
        assert!(p.atualiza && p.discreto() && !p.silencioso);
        assert_eq!(p.volta, ["--bandeja"]);
        assert!(!le("/P /UPDATE /R /ARGS --janela").discreto());
    }

    #[test]
    fn o_modo_silencioso_continua_valendo() {
        assert!(le("/S").silencioso);
    }
}
