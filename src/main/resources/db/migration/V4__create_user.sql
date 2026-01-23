INSERT INTO user_credential (
                          email,
                          password_hash,
                          status,
                          roles,
                          scopes
                      ) VALUES (
                          'test2@nemesys.com',
                          '$2a$10$ILMJsefrQOmcA2lZ9OzwBuhQOMmKkzIKUWrY0D0zbKXOS3zv24XXK',
                          'ACTIVE',
                          'ROLE_USER',
                          'auth:read,auth:write'
                      );