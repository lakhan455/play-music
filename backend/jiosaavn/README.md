# Play Music catalog deployment

Based on the uploaded sumitkolhe/jiosaavn-api MIT source; original documentation follows below.

This deployment adds a Node entry point, bounded upstream requests, explicit upstream error reporting, fixed application User-Agent, search coalescing and a 20-minute in-memory search cache. `/healthz` reports process readiness only. Test `/api/search/songs?query=kesariya&limit=5&page=1` for real catalog availability; expect `success: true` with a nonempty `data.results` array. Server hosting does not guarantee the upstream accepts a cloud IP.

Build: `npm ci --include=dev --ignore-scripts && npm run build`

Start: `npm start` (binds 0.0.0.0:$PORT; defaults to 10000). No database or keys are required by this adapter. Free Render can cold-start after idle.

# JioSaavn API

![GitHub License](https://img.shields.io/github/license/sumitkolhe/jiosaavn-api)
![GitHub Release](https://img.shields.io/github/v/release/sumitkolhe/jiosaavn-api)

An Unofficial API for downloading high-quality songs, albums, playlists, and more from [JioSaavn](https://jiosaavn.com).

## 📚 Documentation

Check out the [API documentation](https://saavn.dev/docs) for detailed information on how to use the API.

## 📰 Changelog

For a detailed list of changes, see the [CHANGELOG](CHANGELOG.md).

## 🔌 Running Locally

1. Clone the repository:

   ```sh
   git clone https://github.com/sumitkolhe/jiosaavn-api
   cd jiosaavn-api
   ```

### Using Docker

```sh
docker-compose up
```

OR

### Manually

> [!NOTE]
> You need `Bun(1.0.29+)` or `Node.js(v20+)`

2. Install the required dependencies:

   ```sh
   bun install
   ```

3. Launch the development server:

   ```sh
   bun run dev
   ```

## ☁️ Deploying Your Own Instance

JioSaavn API can be deployed to either Cloudflare Workers or Vercel. Below are the instructions for deploying to each platform.

### Cloudflare Workers

[![Deploy with Cloudflare Workers](https://deploy.workers.cloudflare.com/button)](https://deploy.workers.cloudflare.com/?url=https://github.com/sumitkolhe/jiosaavn-api)

### Vercel

[![Deploy with Vercel](https://vercel.com/button)](https://vercel.com/new/clone?repository-url=https://github.com/sumitkolhe/jiosaavn-api)

## 📜 License

This project is distributed under the [MIT License](https://opensource.org/licenses/MIT). For more information, see the [LICENSE](LICENSE) file included in this repository.
