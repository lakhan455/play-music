import type { OpenAPIHono } from '@hono/zod-openapi'
import {createJamendoMetadata,JamendoError} from './jamendo-core.mjs'
export function registerJamendo(app:OpenAPIHono){
 const enabled=process.env.JAMENDO_ENABLED==='true'&&process.env.JAMENDO_USAGE==='non-commercial';
 const provider=createJamendoMetadata({enabled,streaming:enabled,clientId:process.env.JAMENDO_CLIENT_ID||''});
 app.get('/api/jamendo/search',async c=>{
  try{return c.json(await provider.search(c.req.query('q')||'',Number(c.req.query('page')||1),{signal:c.req.raw.signal}));}
  catch(e){const error=e instanceof JamendoError?e:new JamendoError('Jamendo search is unavailable.');return c.json({error:error.message,retryAfter:error.retryAfter},error.status as 400|404|429|503);}
 });
 app.get('/api/jamendo/stream',async c=>{
  try{return c.json(await provider.stream(c.req.query('id')||'',{signal:c.req.raw.signal}));}
  catch(e){const error=e instanceof JamendoError?e:new JamendoError('Jamendo streaming is unavailable.');return c.json({error:error.message,retryAfter:error.retryAfter},error.status as 400|404|429|503);}
 });
}
