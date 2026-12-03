// Adds what depends on the machine building the app. Everything else is in app.json.
module.exports = ({ config }) => {
  const mapsKey = process.env.GOOGLE_MAPS_ANDROID_API_KEY;
  return {
    ...config,
    android: { ...config.android, ...(mapsKey ? { config: { googleMaps: { apiKey: mapsKey } } } : {}) },
    extra: { ...config.extra, androidMaps: !!mapsKey },
  };
};
