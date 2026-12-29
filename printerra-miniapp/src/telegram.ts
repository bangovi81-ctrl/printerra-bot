type TelegramWebApp = {
  initData: string;
  platform?: string;
  isVersionAtLeast?: (version: string) => boolean;
  downloadFile?: (params: {url: string; file_name: string}, callback?: (accepted: boolean) => void) => void;
  openLink?: (url: string) => void;
  colorScheme?: "light" | "dark";
  ready: () => void;
  expand: () => void;
  close?: () => void;
  onEvent?: (event: string, cb: () => void) => void;
  offEvent?: (event: string, cb: () => void) => void;
  setHeaderColor?: (color: string) => void;
  setBackgroundColor?: (color: string) => void;
};
declare global { interface Window { Telegram?: { WebApp?: TelegramWebApp } } }
export const telegram = window.Telegram?.WebApp;
export function configureTelegram() {
  if (telegram?.initData) {
    telegram.ready();
    telegram.expand();
    const sync = () => {
      const dark = telegram.colorScheme === "dark";
      document.documentElement.dataset.theme = dark ? "dark" : "light";
      try {
        telegram.setHeaderColor?.(dark ? "#171d29" : "#ffffff");
        telegram.setBackgroundColor?.(dark ? "#101520" : "#f4f5f7");
      } catch { /* older Telegram clients */ }
    };
    sync();
    telegram.onEvent?.("themeChanged", sync);
    return () => telegram.offEvent?.("themeChanged", sync);
  }
}
export const testLoginAllowed =
  (import.meta.env.DEV || import.meta.env.VITE_ALLOW_TEST_LOGIN === "true") &&
  ["localhost","127.0.0.1","[::1]"].includes(window.location.hostname);
