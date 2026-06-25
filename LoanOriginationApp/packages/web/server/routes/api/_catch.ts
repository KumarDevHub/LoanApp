export default defineEventHandler(async (event) => {
  // Global error handler
  return {
    statusCode: 500,
    statusMessage: "Internal Server Error",
  };
});
