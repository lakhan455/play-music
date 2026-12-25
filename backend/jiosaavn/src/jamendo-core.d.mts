export interface JamendoOptions {enabled?:boolean;streaming?:boolean;clientId?:string;fetcher?:typeof fetch;timeout?:number;clock?:()=>number}
export class JamendoError extends Error {status:number;retryAfter:number}
export function createJamendoMetadata(options:JamendoOptions):{search(query:string,page?:number,options?:{signal?:AbortSignal}):Promise<unknown>;stream(id:string,options?:{signal?:AbortSignal}):Promise<unknown>};
