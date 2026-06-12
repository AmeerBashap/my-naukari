import { registerPlugin } from '@capacitor/core';

const AppLauncher = registerPlugin('NaukriLauncher');

export const checkAppInstalled = async (packageName) => {
  try {
    const { installed } = await AppLauncher.checkAppInstalled({ packageName });
    return { success: true, installed };
  } catch (error) {
    console.error(`Error checking ${packageName}:`, error);
    return { success: false, error: error.message || JSON.stringify(error) };
  }
};

export const launchApp = async (packageName) => {
  try {
    await AppLauncher.openApp({ packageName });
    return { success: true };
  } catch (error) {
    console.error(`Error launching ${packageName}:`, error);
    return { success: false, error: error.message || JSON.stringify(error) };
  }
};

export const startAutomation = async (config) => {
  try {
    await AppLauncher.startAutomation(config);
    return { success: true };
  } catch (error) {
    console.error('Error starting automation:', error);
    return { success: false, error: error.message || JSON.stringify(error) };
  }
};

export const checkNaukriInstalled = () => checkAppInstalled('naukriApp.appModules.login');
export const openNaukriApp = () => launchApp('naukriApp.appModules.login');

export default AppLauncher;
