import { createRequire } from "node:module";
import path from "node:path";
import { fileURLToPath } from "node:url";

const testRoot = path.dirname(fileURLToPath(import.meta.url));
const appRoot = path.resolve(
  testRoot,
  "..",
  "Room-and-Lecture-Hall-Management-and-Booking-System-"
);
const require = createRequire(path.join(appRoot, "package.json"));
const { defineConfig } = require("vite");
const react = require("@vitejs/plugin-react").default;

export default defineConfig({
  root: appRoot,
  plugins: [react()],
  resolve: {
    alias: [
      {
        find: path.resolve(appRoot, "src/firebase.js"),
        replacement: path.resolve(testRoot, "src/firebase.emulator.js")
      }
    ]
  },
  server: {
    host: "127.0.0.1",
    port: 5173,
    strictPort: true
  }
});
