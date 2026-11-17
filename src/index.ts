// src/index.ts — yalnızca listen.
import { createApp } from "./app";
import { env } from "./config/env";

const app = createApp();

app.listen(env.PORT, () => {
  console.error(`Kampüsün Nabzı API ${env.PORT} portunda dinliyor (${env.NODE_ENV}).`);
});
