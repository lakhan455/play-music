import {randomBytes,createHash,timingSafeEqual} from 'node:crypto'
import {OAuth2Client} from 'google-auth-library'
import {SignJWT,jwtVerify} from 'jose'
import {bodyLimit} from 'hono/body-limit'
import {getCookie,setCookie,deleteCookie} from 'hono/cookie'
import type {OpenAPIHono} from '@hono/zod-openapi'
export const APP_REDIRECT='in.mehfil.music://oauth'
const token=()=>randomBytes(32).toString('base64url')
export const challenge=(value:string)=>createHash('sha256').update(value).digest('base64url')
const equal=(a:string,b:string)=>{const x=Buffer.from(a),y=Buffer.from(b);return x.length===y.length&&timingSafeEqual(x,y)}
const valid=(value:string)=>/^[A-Za-z0-9_-]{43}$/.test(value)
type User={id:string;name:string;email:string;picture:string}
type Config={clientId:string;clientSecret:string;origin:string;sessionSecret:string}
export function readAuthConfig(env:NodeJS.ProcessEnv=process.env):Config|null{
 const clientId=env.GOOGLE_OAUTH_CLIENT_ID||'',clientSecret=env.GOOGLE_OAUTH_CLIENT_SECRET||'',origin=env.AUTH_PUBLIC_ORIGIN||'',sessionSecret=env.AUTH_SESSION_SECRET||''
 try{const url=new URL(origin);if(url.protocol!=='https:'||url.origin!==origin||!clientId.endsWith('.apps.googleusercontent.com')||!clientSecret||sessionSecret.length<32)return null;return{clientId,clientSecret,origin,sessionSecret}}catch{return null}
}
export class Handoffs{
 entries=new Map<string,{user:User;state:string;pkce:string;until:number;attempts:number}>()
 issue(user:User,state:string,pkce:string,now=Date.now()){for(const [id,item]of this.entries)if(item.until<now)this.entries.delete(id);if(this.entries.size>=200)throw Error('Busy');const code=token();this.entries.set(code,{user,state,pkce,until:now+60000,attempts:0});return code}
 redeem(code:string,state:string,verifier:string,now=Date.now()){
  const item=this.entries.get(code);if(!item||item.until<now){this.entries.delete(code);return null}if(++item.attempts>5){this.entries.delete(code);return null}
  if(!valid(verifier)||!equal(state,item.state)||!equal(challenge(verifier),item.pkce))return null;this.entries.delete(code);return item.user
 }
}
export function registerMobileAuth(app:OpenAPIHono){
 app.use('/api/mobile-auth/exchange',bodyLimit({maxSize:4096,onError:c=>c.json({error:'Request too large.'},413)}))
 const handoffs=new Handoffs(),flows=new Map<string,{state:string;pkce:string;nonce:string;until:number}>()
 app.get('/api/mobile-auth/config',c=>c.json({enabled:!!readAuthConfig(),provider:'google',message:readAuthConfig()?'':'Google sign-in setup is pending.'}))
 app.get('/auth/google/start',c=>{
  const cfg=readAuthConfig();if(!cfg)return c.text('Google sign-in is not configured yet.',503)
  const state=c.req.query('app_state')||'',pkce=c.req.query('code_challenge')||'';if(!valid(state)||!valid(pkce))return c.text('Invalid sign-in request.',400)
  const now=Date.now();for(const [id,v]of flows)if(v.until<now)flows.delete(id);if(flows.size>=200)return c.text('Please try again shortly.',429)
  const id=token(),nonce=token();flows.set(id,{state,pkce,nonce,until:now+600000});setCookie(c,'__Host-play-auth',id,{secure:true,httpOnly:true,sameSite:'Lax',path:'/',maxAge:600})
  const oauth=new OAuth2Client(cfg.clientId,cfg.clientSecret,cfg.origin+'/auth/google/callback')
  return c.redirect(oauth.generateAuthUrl({scope:['openid','email','profile'],state:id,nonce,prompt:'select_account'}))
 })
 app.get('/auth/google/callback',async c=>{
  const cfg=readAuthConfig();if(!cfg)return c.text('Sign-in setup is pending.',503)
  const state=c.req.query('state')||'',flow=flows.get(state),cookie=getCookie(c,'__Host-play-auth')||''
  if(!flow||flow.until<Date.now()||!equal(state,cookie))return c.text('Sign-in expired. Return to Play Music and try again.',400)
  flows.delete(state);deleteCookie(c,'__Host-play-auth',{path:'/',secure:true});if(c.req.query('error'))return c.text('Google sign-in was cancelled. Return to Play Music.',400)
  try{
   const code=c.req.query('code');if(!code||code.length>4096)return c.text('Missing sign-in code.',400)
   const oauth=new OAuth2Client(cfg.clientId,cfg.clientSecret,cfg.origin+'/auth/google/callback'),result=await oauth.getToken(code)
   if(!result.tokens.id_token)throw Error('Missing identity');const ticket=await oauth.verifyIdToken({idToken:result.tokens.id_token,audience:cfg.clientId}),payload=ticket.getPayload() as ReturnType<typeof ticket.getPayload>&{nonce?:string}
   if(!payload?.sub||!payload.email||!payload.email_verified||!equal(payload.nonce||'',flow.nonce))throw Error('Invalid identity')
   const user={id:payload.sub,name:payload.name||'',email:payload.email,picture:payload.picture||''},handoff=handoffs.issue(user,flow.state,flow.pkce)
   c.header('Cache-Control','no-store');c.header('Referrer-Policy','no-referrer');return c.redirect(APP_REDIRECT+'?'+new URLSearchParams({code:handoff,state:flow.state}))
  }catch{return c.text('Google sign-in could not be verified. Return to Play Music and try again.',401)}
 })
 app.post('/api/mobile-auth/exchange',async c=>{
  const cfg=readAuthConfig();if(!cfg)return c.json({error:'Sign-in setup is pending.'},503)
  if(Number(c.req.header('content-length')||0)>4096)return c.json({error:'Request too large.'},413)
  try{const body=await c.req.json();const user=handoffs.redeem(String(body.code||''),String(body.state||''),String(body.code_verifier||''));if(!user)return c.json({error:'Sign-in code expired or invalid.'},401)
   const jwt=await new SignJWT({name:user.name,email:user.email,picture:user.picture}).setProtectedHeader({alg:'HS256'}).setSubject(user.id).setIssuer(cfg.origin).setAudience('in.mehfil.music').setIssuedAt().setExpirationTime('7d').sign(new TextEncoder().encode(cfg.sessionSecret));c.header('Cache-Control','no-store');return c.json({token:jwt,user,expiresAt:Date.now()+7*86400000})
  }catch{return c.json({error:'Invalid sign-in request.'},400)}
 })
 app.get('/api/mobile-auth/me',async c=>{
  const cfg=readAuthConfig();if(!cfg)return c.json({error:'Sign-in setup is pending.'},503)
  try{const auth=c.req.header('Authorization')||'';if(!auth.startsWith('Bearer ')||auth.length>8192)throw Error();const verified=await jwtVerify(auth.slice(7),new TextEncoder().encode(cfg.sessionSecret),{issuer:cfg.origin,audience:'in.mehfil.music',algorithms:['HS256']});const p=verified.payload;c.header('Cache-Control','no-store');return c.json({user:{id:p.sub,name:p.name,email:p.email,picture:p.picture}})}catch{return c.json({error:'Sign in again.'},401)}
 })
}
