#[derive(Debug, Clone, PartialEq)]
pub enum Novidade {
    Nada,
    Estado,
    StatusCompleto,
    BandasEq,
    Confirmado(u8, Vec<u8>),
    ModoMudou,
    BuscaParou,
    Encaixe(u8, u8),
    Autoteste(u32),
    AcaoDoApp(bool),
    Bixby,
    Cabeca([f32; 4]),
    Superaquecimento,
}
