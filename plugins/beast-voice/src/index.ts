import { registerPlugin } from '@capacitor/core';

export interface BeastVoicePlugin {
  warmup(): Promise<{ ttsReady: boolean }>;
  isAvailable(): Promise<{ tts: boolean; stt: boolean }>;
  speak(options: { text: string; lang?: string; rate?: number }): Promise<{ spoken: boolean }>;
  stop(): Promise<void>;
  listen(options?: { lang?: string }): Promise<{ transcript: string }>;
  cancelListen(): Promise<void>;
}

const BeastVoice = registerPlugin<BeastVoicePlugin>('BeastVoice');

export default BeastVoice;
