/// <reference types="vite/client" />
/// <reference types="vite-plugin-pwa/client" />

interface LuZydaNAndroidBridge {
  openGoogleLoginInCustomTab?: (url?: string) => void;
  openExternalUrl?: (url: string) => void;
  saveTextFile?: (filename: string, content: string, mimeType: string) => void;
  isNativeWrapper?: () => boolean;
}

interface Window {
  LuZydaNAndroid?: LuZydaNAndroidBridge;
}

