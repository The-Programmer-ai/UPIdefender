// Runs the api/ functions under `npm run dev`; Vercel runs them itself in production.
import { loadEnv, type Plugin } from 'vite'
export default function devApi(): Plugin {
  return {
    name: 'dev-api',
    configureServer(server) {
      Object.assign(process.env, loadEnv(server.config.mode, server.config.root, ['RAZORPAY_', 'DEMO_']))
      server.middlewares.use('/api/payments', async (req: any, res: any) => {
        const id = req.url.split('?')[0].slice(1)
        res.status = (code: number) => { res.statusCode = code; return res }
        res.json = (body: unknown) => { res.setHeader('content-type', 'application/json'); res.end(JSON.stringify(body)) }
        try {
          let raw = ''
          for await (const chunk of req) raw += chunk
          req.body = raw ? JSON.parse(raw) : {}
          req.query = { id }
          const mod = await server.ssrLoadModule(id ? '/api/payments/[id].ts' : '/api/payments/index.ts')
          await mod.default(req, res)
        } catch { res.status(500).json({ error: 'server' }) }
      })
    }
  }
}
