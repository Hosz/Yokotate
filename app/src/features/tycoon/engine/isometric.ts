export const TILE_WIDTH = 64
export const TILE_HEIGHT = 32

export interface ScreenPoint {
  x: number
  y: number
}

/**
 * Converte coordenadas da grade lógica (gridX, gridY) para posição isométrica em tela.
 */
export function gridToIso(gridX: number, gridY: number): ScreenPoint {
  return {
    x: (gridX - gridY) * (TILE_WIDTH / 2),
    y: (gridX + gridY) * (TILE_HEIGHT / 2),
  }
}

/**
 * Profundidade de renderização (painter's algorithm) para sprites isométricos.
 */
export function isoDepth(gridX: number, gridY: number): number {
  return gridX + gridY
}
