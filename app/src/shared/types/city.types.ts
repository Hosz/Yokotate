export type DistrictEra = 'QUIET_SUBURB' | 'COMMERCIAL_NEIGHBORHOOD' | 'TECH_METROPOLIS'
export type StressStatus = 'STABLE' | 'OVERLOAD' | 'COLLAPSE'
export type WeatherState = 'CLEAR_SKY' | 'LOFI_RAIN' | 'BLACKOUT_FOG'
export type LightingMode = 'DAY' | 'NIGHT'
export type MegaprojectPhase = 'LAND_CONES' | 'FOUNDATION' | 'STEEL_STRUCTURE' | 'INAUGURATED'

export interface DistrictState {
  era: DistrictEra
  stressStatus: StressStatus
  weather: WeatherState
  rationingActive: boolean
  activeDecrees: string[]
}

export interface MegaprojectState {
  goalId: string
  name: string
  settledPct: number
  phase: MegaprojectPhase
}

export interface CityStateResponse {
  timestamp: string
  lightingMode: LightingMode
  myDistrict: DistrictState
  partnerDistrict?: Pick<DistrictState, 'era' | 'stressStatus' | 'weather'>
  metropolitanPlaza: {
    sharedVaultBalance: number
    megaprojects: MegaprojectState[]
  }
}
