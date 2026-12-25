import { tr } from './idioma.js';

export const JUNTOS = 5;
const TEMAS = [
  [tr('Ruídos'), [['branco', tr('Ruído branco')], ['rosa', tr('Ruído rosa')], ['marrom', tr('Ruído marrom')], ['verde', tr('Ruído verde')], ['grave', tr('Ruído grave')]]],
  [tr('Chuva'), [['chuva_leve', tr('Chuva leve')], ['chuva_telhado', tr('Chuva no telhado')], ['chuva_janela', tr('Chuva na janela')], ['chuva_floresta', tr('Chuva na floresta')], ['chuva_bosque', tr('Chuva no bosque')], ['chuva_calha', tr('Chuva na calha')], ['chuva_cabana', tr('Chuva na cabana')], ['trovoada', tr('Trovoada')], ['trovoada_verao', tr('Tempestade de verão')], ['trovao_longe', tr('Trovão ao longe')]]],
  [tr('Água'), [['mar', tr('Mar')], ['mar_calmo', tr('Mar calmo')], ['praia', tr('Praia')], ['ondas', tr('Ondas')], ['ondas_longas', tr('Ondas na costa')], ['ondas_lentas', tr('Ondas lentas')], ['rio', tr('Rio')], ['rio_largo', tr('Rio largo')], ['riacho', tr('Riacho')], ['riachinho', tr('Riachinho')], ['corrego', tr('Córrego')], ['correnteza', tr('Correnteza')], ['cachoeira', tr('Cachoeira')], ['fonte_praca', tr('Fonte da praça')], ['fonte_termal', tr('Fonte termal')], ['barco', tr('Barco à noite')], ['aquario', tr('Aquário')], ['chuveiro', tr('Chuveiro')]]],
  [tr('Natureza'), [['floresta', tr('Floresta')], ['mata_dia', tr('Mata de dia')], ['bosque', tr('Bosque tranquilo')], ['passaros', tr('Pássaros')], ['primavera', tr('Primavera')], ['rouxinol', tr('Cuco e rouxinol')], ['grilos', tr('Grilos')], ['noite_mata', tr('Noite na mata')], ['noite_varanda', tr('Noite na varanda')], ['sapos', tr('Sapos e grilos')], ['vento', tr('Vento')], ['vento_suave', tr('Vento suave')], ['vento_montanha', tr('Vento na montanha')], ['vento_arvores', tr('Vento nas árvores')], ['brisa', tr('Brisa')]]],
  [tr('Aconchego'), [['lareira', tr('Lareira')], ['lareira_estalos', tr('Lareira estalando')], ['lareira_chuva', tr('Lareira com chuva')], ['fogueira', tr('Fogueira')], ['gato', tr('Gato ronronando')], ['sinos_vento', tr('Sinos de vento')], ['taca', tr('Taça tibetana')]]],
  [tr('Calma'), [['aurora', tr('Aurora')], ['noite_calma', tr('Noite calma')], ['horizonte', tr('Horizonte')], ['profundo', tr('Profundo')]]],
  [tr('Lugares'), [['cafe', tr('Refeitório')], ['bar', tr('Bar')], ['biblioteca', tr('Biblioteca')], ['sala_estudo', tr('Sala de estudo')], ['cidade', tr('Rua da cidade')], ['teclado', tr('Teclado')], ['sinos_igreja', tr('Sinos de igreja')]]],
  [tr('Viagem'), [['cabine', tr('Cabine de avião')], ['trem', tr('Trem')], ['trem_moderno', tr('Trem moderno')], ['trem_vapor', tr('Trem a vapor')], ['metro', tr('Estação de metrô')], ['navio', tr('Navio por dentro')], ['nave', tr('Nave espacial')]]],
  [tr('Máquinas'), [['ventilador', tr('Ventilador')], ['ar_condicionado', tr('Ar-condicionado')], ['secadora', tr('Secadora')]]],
];
export const TEMPOS_DO_SOM = [[0, tr('Sem parar')], ...[10, 15, 20, 30, 45, 60, 90, 120, 180, 240, 480].map(n => [n, tr('{0} min', n)])];
export const TEMAS_DE_SOM = TEMAS;
export const NOME_DO_SOM = Object.fromEntries(TEMAS.flatMap(([, l]) => l));
const PRONTAS = { 'Noite no brejo': tr('Noite no brejo'), 'Cabana na chuva': tr('Cabana na chuva'), Acampamento: tr('Acampamento'), 'Praia ao entardecer': tr('Praia ao entardecer'), 'Floresta viva': tr('Floresta viva'), 'Sono profundo': tr('Sono profundo'), Meditar: tr('Meditar'), Estudar: tr('Estudar'), 'Trem noturno': tr('Trem noturno'), 'Voo tranquilo': tr('Voo tranquilo') };
export const nomeDaMistura = n => PRONTAS[n] ?? n;
