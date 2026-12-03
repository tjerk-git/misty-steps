import { bindings, defineConfig } from "cf/config";

// The Misty Steps tester sign-up page: static files in public/ plus POST /api/signup into D1; and, on misty.potloodgum.com, the walk form (/form, POST /api/walk, POST /api/place).
export default defineConfig({
  worker: {
    name: "misty-testers",
    compatibilityDate: "2026-09-21",
    entrypoint: "./src/index.ts",
    observability: { enabled: false },
    domains: ["testers.potloodgum.com", "misty.potloodgum.com"],
    // Every request passes the Worker, so misty.potloodgum.com can serve only the walk form (see src/index.ts).
    assets: { runWorkerFirst: true },
    env: {
      DB: bindings.d1({ name: "misty-testers" }),
      ASSETS: bindings.assets(),
      // Todododo pulls new sign-ups with this bearer token (GET /api/pending, POST /api/ack).
      TESTERS_EXPORT_TOKEN: bindings.secret(),
    },
  },
});
