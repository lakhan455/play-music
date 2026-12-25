import { serve } from '@hono/node-server'
import app from './server'
import {registerYoutube} from './youtube'
import {registerMobileAuth} from './mobile-auth'
import {registerJamendo} from './jamendo'
registerYoutube(app)
registerMobileAuth(app)
registerJamendo(app)
const port = Number(process.env.PORT || 10000)
const server = serve({ fetch: app.fetch, hostname: '0.0.0.0', port })
console.log(JSON.stringify({ event: 'catalog_listening', port }))
for (const signal of ['SIGTERM', 'SIGINT']) process.on(signal, () => server.close(() => process.exit(0)))
