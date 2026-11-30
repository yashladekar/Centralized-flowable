import { betterAuth } from "better-auth";
import { jwt } from "better-auth/plugins";
import { pool } from "./db";

export const auth = betterAuth({
  baseURL: process.env.BETTER_AUTH_URL ?? "http://localhost:3000",
  secret: process.env.BETTER_AUTH_SECRET ?? "neo-workflow-platform-dev-secret-change-me",
  database: pool,
  emailAndPassword: {
    enabled: true,
  },
  user: {
    additionalFields: {
      role: {
        type: "string",
        required: false,
        defaultValue: "ROLE_EMPLOYEE",
        input: false,
      },
      department: {
        type: "string",
        required: false,
        defaultValue: "ENGINEERING",
        input: false,
      },
    },
  },
  plugins: [
    jwt({
      jwks: {
        keyPairConfig: {
          alg: "RS256",
        },
      },
      jwt: {
        definePayload: ({ user }) => ({
          id: user.id,
          email: user.email,
          role: user.role ?? "ROLE_EMPLOYEE",
          department: user.department ?? "ENGINEERING",
        }),
      },
    }),
  ],
});
