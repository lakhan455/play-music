import { type Endpoints } from '#common/constants'
import type { ApiContextEnum } from '#common/enums'
import { HTTPException } from 'hono/http-exception'
type EndpointValue = (typeof Endpoints)[keyof typeof Endpoints]
interface FetchParams { endpoint: EndpointValue; params: Record<string, string | number>; context?: ApiContextEnum }
interface FetchResponse<T> { data: T; ok: Response['ok'] }
const TTL = 20 * 60 * 1000
const publicMetadata = new Set(['song.getDetails','artist.getArtistMoreSong','artist.getArtistMoreAlbum','artist.getArtistPageDetails','content.getAlbumDetails','playlist.getDetails'])
const cache = new Map<string, { expires: number; data: unknown }>()
const pending = new Map<string, Promise<FetchResponse<unknown>>>()
let blockedUntil = 0
export const upstreamStatus = { status: null as number | null, checkedAt: null as string | null }
export const useFetch = async <T>({ endpoint, params, context }: FetchParams): Promise<FetchResponse<T>> => {
  const url = new URL('https://www.jiosaavn.com/api.php')
  for (const [k,v] of Object.entries({ __call: endpoint.toString(), _format: 'json', _marker: '0', api_version: '4', ctx: context || 'web6dot0', ...params })) url.searchParams.set(k, String(v))
  url.searchParams.sort()
  const key = url.toString(), isSearch = endpoint.toString() === 'search.getResults', cacheable = isSearch || publicMetadata.has(endpoint.toString())
  const saved = cache.get(key)
  if (cacheable && saved && saved.expires > Date.now()) return { data: saved.data as T, ok: true }
  if (saved) cache.delete(key)
  if (blockedUntil > Date.now()) throw new HTTPException(429, { message: `Music provider rate limited this server. Retry after ${Math.ceil((blockedUntil-Date.now())/1000)} seconds.` })
  const existing = pending.get(key)
  if (existing) return existing as Promise<FetchResponse<T>>
  const task = (async (): Promise<FetchResponse<unknown>> => {
    let response: Response
    try { response = await fetch(url, { headers: { Accept: 'application/json', 'User-Agent': 'PlayMusic/1.6 (+https://github.com/lakhan455/play-music)' }, redirect: 'error', signal: AbortSignal.timeout(8000) }) }
    catch { throw new HTTPException(503, { message: 'Music provider did not respond. Cached searches and imported audio are still available.' }) }
    upstreamStatus.status = response.status; upstreamStatus.checkedAt = new Date().toISOString()
    if (!response.ok) {
      if (response.status === 429) { const retry = Number(response.headers.get('retry-after')); blockedUntil = Date.now() + (Number.isFinite(retry) && retry > 0 ? Math.min(retry,120) : 30)*1000 }
      throw new HTTPException(response.status === 429 ? 429 : 503, { message: `Music provider refused this server (HTTP ${response.status}). Hosting is online; the music source is unavailable.` })
    }
    let data: unknown
    try { const raw = await response.text(); if (raw.length > 6*1024*1024) throw Error(); data = JSON.parse(raw) }
    catch { throw new HTTPException(502, { message: 'Music provider returned an invalid response.' }) }
    if (isSearch && (!data || !Array.isArray((data as { results?: unknown }).results))) throw new HTTPException(502, { message: 'Music provider did not return a valid song list.' })
    if (cacheable && data && typeof data === 'object' && !('error' in data)) { const size=JSON.stringify(data).length; if(size<=512*1024){cache.set(key,{expires:Date.now()+(isSearch?TTL:120000),data});while(cache.size>64)cache.delete(cache.keys().next().value!)} }
    return { data, ok: true }
  })()
  pending.set(key, task)
  try { return await task as FetchResponse<T> } finally { pending.delete(key) }
}
