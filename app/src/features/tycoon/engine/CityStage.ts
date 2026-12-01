import { Application, Container, Graphics, TextureStyle } from 'pixi.js'
import { gridToIso, isoDepth } from './isometric'

/**
 * Controlador imperativo do palco PixiJS para o Modo Tycoon (Tokyo Pixel Art).
 * Isolado do ciclo de re-render do React e destruído ao voltar para o Modo Executivo (RNF07).
 */
export class CityStage {
  private app: Application | null = null
  private world = new Container()
  private destroyed = false

  async mount(container: HTMLElement): Promise<void> {
    // RNF08: Mantém nitidez pixel art em grades 32x32 e 64x64 em telas de alta densidade
    TextureStyle.defaultOptions.scaleMode = 'nearest'

    const app = new Application()
    await app.init({
      resizeTo: container,
      backgroundColor: 0x0b1020,
      antialias: false,
      roundPixels: true,
      resolution: window.devicePixelRatio || 1,
      autoDensity: true,
    })

    if (this.destroyed) {
      app.destroy(true)
      return
    }

    this.app = app
    app.canvas.classList.add('pixelated', 'block', 'h-full', 'w-full')
    container.appendChild(app.canvas)

    this.world.sortableChildren = true
    this.world.x = container.clientWidth / 2
    this.world.y = 140
    app.stage.addChild(this.world)

    this.renderPlaceholderGrid()
  }

  private renderPlaceholderGrid(): void {
    const gridSize = 6
    for (let gx = 0; gx < gridSize; gx++) {
      for (let gy = 0; gy < gridSize; gy++) {
        const pos = gridToIso(gx, gy)
        const tile = new Graphics()
        tile.poly([0, 0, 32, 16, 0, 32, -32, 16])
        tile.fill({ color: (gx + gy) % 2 === 0 ? 0x1e293b : 0x162032 })
        tile.stroke({ color: 0x334155, width: 1 })
        tile.x = pos.x
        tile.y = pos.y
        tile.zIndex = isoDepth(gx, gy)
        this.world.addChild(tile)
      }
    }
  }

  destroy(): void {
    this.destroyed = true
    if (this.app) {
      this.app.destroy(true, { children: true, texture: true })
      this.app = null
    }
  }
}
