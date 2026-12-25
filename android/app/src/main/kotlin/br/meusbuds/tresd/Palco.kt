package br.meusbuds.tresd

import android.content.Context
import android.view.Surface
import android.view.TextureView
import br.meusbuds.config.CorDoFone
import com.google.android.filament.Camera
import com.google.android.filament.ColorGrading
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.SwapChain
import com.google.android.filament.SwapChainFlags
import com.google.android.filament.ToneMapper
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.Gltfio
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import kotlin.math.max

class Palco(ctx: Context) {
    private var arranjo = Arranjo()
    private var afasta = 1.0
    private var tela: TextureView? = null
    private val engine = Engine.create()
    private val renderer = engine.createRenderer()
    private val cena = engine.createScene()
    private val vista = engine.createView()
    private val olho = EntityManager.get().create()
    private val camera = engine.createCamera(olho)
    private var troca: SwapChain? = null
    private var longe = 1.0
    private val cores = ColorGrading.Builder().toneMapper(ToneMapper.ACESLegacy()).build(engine)

    private val estudio = Estudio.monta(engine, .62f)
    private val deFrente = listOf(luz(1.6f, 3f, -6f, -8f))
    private val deLado = listOf(luz(3.2f, 6f, -5f, 3f), luz(1.8f, -4f, -2f, -7f))
    private val fabrica = UbershaderProvider(engine)
    private val carregador = AssetLoader(engine, fabrica, EntityManager.get())
    private val modelo = carregador.createAsset(Modelo.pega(ctx))!!
    private val esquerdo = modelo.getFirstEntityByName("BudL")
    private val direito = modelo.getFirstEntityByName("BudR")
    private val estojo = modelo.getFirstEntityByName("CaseRoot")
    private val tampa = modelo.getFirstEntityByName("Lid")
    private val pecasDoEstojo = listOf("Case", "Details", "Lid").map(modelo::getFirstEntityByName)

    val pronto get() = troca != null

    private val superficie = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK).apply {
        isOpaque = false
        renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(s: Surface) {
                troca?.let(engine::destroySwapChain)
                troca = engine.createSwapChain(s, SwapChainFlags.CONFIG_TRANSPARENT)
            }

            override fun onDetachedFromSurface() {
                troca?.let(engine::destroySwapChain)
                troca = null
                engine.flushAndWait()
            }

            override fun onResized(largura: Int, altura: Int) = enquadra(largura, altura)
        }
    }

    init {
        ResourceLoader(engine).run {
            loadResources(modelo)
            destroy()
        }
        modelo.releaseSourceData()
        cena.addEntities(modelo.entities)
        cena.indirectLight = estudio.first
        deFrente.forEach(cena::addEntity)
        camera.setExposure(1f)
        vista.scene = cena
        vista.camera = camera
        vista.colorGrading = cores
        vista.blendMode = View.BlendMode.TRANSLUCENT
        vista.multiSampleAntiAliasingOptions = vista.multiSampleAntiAliasingOptions.apply { enabled = true }
        renderer.clearOptions = Renderer.ClearOptions().apply { clear = true }
    }

    fun mostra(tela: TextureView, arranjo: Arranjo, afasta: Double) {
        this.arranjo = arranjo
        this.afasta = afasta
        this.tela = tela
        deLado.forEach { if (arranjo.deLado) cena.addEntity(it) else cena.remove(it) }
        superficie.attachTo(tela)
    }

    fun guarda() {
        superficie.detach()
        tela?.surfaceTextureListener = null
        tela = null
    }

    private fun luz(forca: Float, x: Float, y: Float, z: Float): Int {
        val e = EntityManager.get().create()
        LightManager.Builder(LightManager.Type.DIRECTIONAL).color(1f, 1f, 1f).intensity(forca).direction(x, y, z).build(engine, e)
        return e
    }

    fun pinta(cor: CorDoFone) {
        camera.setExposure(1 / clareza(cor))
        pinta(modelo.instance.materialInstances, cor)
    }

    private fun enquadra(largura: Int, altura: Int) {
        val proporcao = largura.toDouble() / max(1, altura)
        val z = Lente.distancia(arranjo.deLado, proporcao) * afasta
        vista.viewport = Viewport(0, 0, largura, altura)
        camera.setProjection(Lente.ABERTURA, proporcao, 5.0, 200.0, Camera.Fov.VERTICAL)
        longe = z
    }

    fun desenha(nanos: Long) {
        val t = troca ?: return
        val z = longe * arranjo.recuoDaCamera
        camera.lookAt(0.0, 0.0, z, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0)
        poe(esquerdo, arranjo.esquerdo)
        poe(direito, arranjo.direito)
        val e = arranjo.estojo
        transforma(estojo, matriz(e.lugar, e.giro, e.tamanho))
        transforma(tampa, matriz(Ponto(0f, -.21f, -2.38f), giraX(arranjo.tampa), 1f))
        pecasDoEstojo.forEach { mostra(it, e.visivel) }
        if (renderer.beginFrame(t, nanos)) {
            renderer.render(vista)
            renderer.endFrame()
        }
    }

    private fun poe(entidade: Int, p: Arranjo.Peca) {
        transforma(entidade, matriz(p.lugar, p.giro, p.tamanho))
        mostra(entidade, p.visivel)
    }

    private fun transforma(entidade: Int, m: FloatArray) {
        val g = engine.transformManager
        g.setTransform(g.getInstance(entidade), m)
    }

    private fun mostra(entidade: Int, sim: Boolean) {
        val g = engine.renderableManager
        g.getInstance(entidade).takeIf { it != 0 }?.let { g.setLayerMask(it, 0xFF, if (sim) 1 else 0) }
    }

    fun fecha() {
        carregador.destroyAsset(modelo)
        carregador.destroy()
        fabrica.destroyMaterials()
        fabrica.destroy()
        (deFrente + deLado).forEach(engine::destroyEntity)
        engine.destroyIndirectLight(estudio.first)
        engine.destroyTexture(estudio.second)
        engine.destroyColorGrading(cores)
        engine.destroyRenderer(renderer)
        engine.destroyView(vista)
        engine.destroyScene(cena)
        engine.destroyCameraComponent(olho)
        engine.destroy()
    }

    companion object {
        init {
            Gltfio.init()
        }
    }
}
