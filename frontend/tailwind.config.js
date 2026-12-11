import { nextui } from "@nextui-org/react";
import typography from "@tailwindcss/typography";

/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
    "./node_modules/@nextui-org/theme/dist/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      fontFamily: {
        // System serif stack: no web fonts to download, and it suits long-form reading.
        serif: ["Charter", "Georgia", "Cambria", '"Times New Roman"', "serif"],
      },
      typography: {
        DEFAULT: {
          css: {
            // The plugin wraps inline code in backticks by default; a subtle background reads better.
            "code::before": { content: '""' },
            "code::after": { content: '""' },
            code: {
              backgroundColor: "rgb(231 229 228 / 0.7)",
              borderRadius: "0.25rem",
              padding: "0.1rem 0.35rem",
              fontWeight: "400",
            },
            "pre code": { backgroundColor: "transparent", padding: "0" },
          },
        },
      },
    },
  },
  darkMode: "class",
  plugins: [
    typography,
    // Paper, ink and a red "margin note" accent.
    nextui({
      themes: {
        light: {
          colors: {
            background: "#faf7f2",
            foreground: "#1c1917",
            focus: "#2b3a67",
            primary: { DEFAULT: "#2b3a67", foreground: "#ffffff" },
            secondary: { DEFAULT: "#b23a2e", foreground: "#ffffff" },
          },
        },
      },
    }),
  ],
};
