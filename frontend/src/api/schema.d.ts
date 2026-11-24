export interface paths {
  '/api/v1/auth/login': {
    post: {
      requestBody: { content: { 'application/json': { email: string; senha: string } } };
      responses: { 200: { content: { 'application/json': { accessToken: string } } } };
    };
  };
}
