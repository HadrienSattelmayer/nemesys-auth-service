INSERT INTO user_credential (
                          email,
                          password_hash,
                          status,
                          roles,
                          scopes
                      ) VALUES (
                          'test@nemesys.com',
                          '$2a$10$7QZq6Z5F3YzN9zQe9YtG.Ow0Wm0j6QkQnq8b0yJZcX6KpC4kZKZyW',
                          'ACTIVE',
                          'ROLE_USER',
                          'auth:read,auth:write'
                      );