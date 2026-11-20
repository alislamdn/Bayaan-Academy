// Copies the static web app in ./web into ./dist for Netlify to publish.
import { cpSync, rmSync, mkdirSync } from "node:fs";

rmSync("dist", { recursive: true, force: true });
mkdirSync("dist", { recursive: true });
cpSync("web", "dist", { recursive: true });
console.log("Built web app into dist/");
