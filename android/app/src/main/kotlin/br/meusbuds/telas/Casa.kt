package br.meusbuds.telas

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import br.meusbuds.R
import br.meusbuds.fone
import br.meusbuds.fone.Aviso
import br.meusbuds.fone.Fone
import br.meusbuds.pecas.DuasColunas
import br.meusbuds.pecas.Rolavel
import br.meusbuds.visual.Largura
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.LocalLargura
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr
import kotlinx.coroutines.flow.collectLatest

enum class Aba(private val frase: String, @param:DrawableRes val icone: Int) {
    Inicio(marca("Início"), R.drawable.ic_fone),
    Som(marca("Som"), R.drawable.ic_som),
    Toques(marca("Toques"), R.drawable.ic_toque),
    Aparelhos(marca("Aparelhos"), R.drawable.ic_troca),
    Ajustes(marca("Ajustes"), R.drawable.ic_ajustes);

    val nome get() = tr(frase)
}

object AbaPedida {
    var atual by mutableStateOf<Aba?>(null)

    fun abre(nome: String?) {
        Aba.entries.firstOrNull { it.name == nome }?.let { atual = it }
    }
}

@Composable
fun Casa() {
    val fone = LocalContext.current.fone
    val c = LocalCores.current
    var aba by rememberSaveable { mutableStateOf(Aba.Inicio) }
    val recados = remember { SnackbarHostState() }
    BackHandler(aba != Aba.Inicio) { aba = Aba.Inicio }
    LaunchedEffect(AbaPedida.atual) {
        aba = AbaPedida.atual ?: return@LaunchedEffect
        AbaPedida.atual = null
    }
    Recados(fone, recados, LocalContext.current)
    CompositionLocalProvider(LocalFone provides fone) {
        CurvaQueChegou()
        BoxWithConstraints {
            val largura = Largura.de(maxWidth)
            CompositionLocalProvider(LocalLargura provides largura) {
                Row(Modifier.background(c.fundo)) {
                    if (largura.menuDoLado) MenuDoLado(aba) { aba = it }
                    Moldura(aba, recados, !largura.menuDoLado) { aba = it }
                }
                EditaPerfil()
            }
        }
    }
}

@Composable
private fun MenuDoLado(aba: Aba, vai: (Aba) -> Unit) {
    val c = LocalCores.current
    NavigationRail(containerColor = c.fundo) {
        Column(Modifier.fillMaxHeight(), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            Aba.entries.forEach { a ->
                NavigationRailItem(
                    a == aba, { vai(a) }, { Icon(painterResource(a.icone), null) }, label = { Text(a.nome) },
                    colors = NavigationRailItemDefaults.colors(
                        selectedIconColor = c.sobreCor, indicatorColor = c.cor, selectedTextColor = c.tinta,
                        unselectedIconColor = c.apagado, unselectedTextColor = c.apagado,
                    ),
                )
            }
        }
    }
}

@Composable
private fun Moldura(aba: Aba, recados: SnackbarHostState, menuEmbaixo: Boolean, vai: (Aba) -> Unit) {
    val c = LocalCores.current
    Scaffold(
        containerColor = c.fundo,
        snackbarHost = { SnackbarHost(recados) },
        bottomBar = {
            if (menuEmbaixo) NavigationBar(containerColor = c.fundo) {
                Aba.entries.forEach { a ->
                    NavigationBarItem(
                        a == aba, { vai(a) }, { Icon(painterResource(a.icone), null) }, label = { Text(a.nome) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = c.sobreCor, indicatorColor = c.cor, selectedTextColor = c.tinta,
                            unselectedIconColor = c.apagado, unselectedTextColor = c.apagado,
                        ),
                    )
                }
            }
        },
    ) { espaco ->
        AnimatedContent(
            aba, Modifier.padding(bottom = espaco.calculateBottomPadding()),
            transitionSpec = {
                val lado = if (targetState > initialState) 1 else -1
                (fadeIn(tween(240)) + slideInHorizontally(tween(340, easing = Ritmo.sai)) { lado * it / 14 }) togetherWith fadeOut(tween(110))
            }, label = "aba",
        ) {
            when (it) {
                Aba.Inicio -> Inicio()
                Aba.Som -> Pagina { TelaSom() }
                Aba.Toques -> Pagina { Toques() }
                Aba.Aparelhos -> Pagina { Aparelhos() }
                Aba.Ajustes -> Pagina { TelaAjustes() }
            }
        }
    }
}

@Composable
private fun Pagina(conteudo: @Composable () -> Unit) {
    val largura = LocalLargura.current
    Rolavel {
        if (largura == Largura.Dupla) {
            DuasColunas(Modifier.statusBarsPadding().widthIn(max = 1160.dp).padding(32.dp, 0.dp, 32.dp, 32.dp), conteudo = conteudo)
        } else Column(Modifier.statusBarsPadding().widthIn(max = 640.dp).padding(horizontal = 20.dp)) {
            conteudo()
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun Recados(fone: Fone, recados: SnackbarHostState, ctx: Context) = LaunchedEffect(fone) {
    fone.avisos.collectLatest {
        when (it) {
            is Aviso.Erro -> recados.showSnackbar(it.texto)
            is Aviso.Aceito -> if (it.campo == "desfazer") recados.showSnackbar(tr("O fone voltou ao que era"))
            Aviso.PrecisaDoSistema -> {
                val r = recados.showSnackbar(tr("O Android não deixou conectar daqui."), tr("Abrir Bluetooth"))
                if (r == SnackbarResult.ActionPerformed) ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
            }
            else -> Unit
        }
    }
}
