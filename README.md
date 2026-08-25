# SPRING-tests-demo

this code is based on the example found on the book "Learning Spring Boot 3.0" by Packt Publishing


To run the application, first make sure node, npm and the packages listed in the package.json files are installed by runing:

> mvn generate-resources

The install the application:

> mvn install

Then run the Application java class called "RestReactDemoApplication".

If you have the docker demon running on Ubuntu and can't run the containerized tests and you are on Ubuntu:

> sudo groupadd docker

> sudo gpasswd -a $USER docker

> sudo service docker restart

> sudo chmod 666 /var/run/docker.soc

## ACL Demo: per-object, per-principal, per-permission (runtime)

You can run the entire demo automatically with:

```bash
bash scripts/acl-demo.sh
```

On Windows Command Prompt:

```bat
scripts\acl-demo.cmd
```

Optional overrides:

```bash
BASE_URL=http://localhost:8080 ALICE_PASS=password BOB_PASS=password CAROL_PASS=password bash scripts/acl-demo.sh
```

This project now supports runtime ACL grants on a specific album:

`POST /api/albums/{id}/share?user={username}&perm={READ|WRITE|DELETE|ADMIN}`

The grant is stored in ACL tables immediately. No redeploy is needed.

### Demo flow (copy/paste)

1. Create (or identify) one target album id.
2. As Alice (owner), grant Bob `READ` and Carol `WRITE` on that same id.
3. Verify Bob can read but not update.
4. Verify Carol can update.
5. Repeat on a different album id to show permissions are object-specific.

```bash
# 1) Create an album as Alice and note the returned id (example: 7)
curl -u alice:password -X POST "http://localhost:8080/api/albums" \
	-H "Content-Type: application/json" \
	-d '{"artist":"Def Leppard","title":"Hysteria","yearOfRelease":1987,"genre":"rock"}'

# 2) Share the same album id with different users and permissions
curl -u alice:password -X POST "http://localhost:8080/api/albums/7/share?user=bob&perm=READ"
curl -u alice:password -X POST "http://localhost:8080/api/albums/7/share?user=carol&perm=WRITE"

# 3) Bob can READ
curl -u bob:password "http://localhost:8080/api/albums/7"

# 3b) Bob cannot WRITE (expected 403)
curl -u bob:password -X PUT "http://localhost:8080/api/albums/7" \
	-H "Content-Type: application/json" \
	-d '{"artist":"Def Leppard","title":"Hysteria (bob edit)","yearOfRelease":1987,"genre":"rock"}'

# 4) Carol can WRITE
curl -u carol:password -X PUT "http://localhost:8080/api/albums/7" \
	-H "Content-Type: application/json" \
	-d '{"artist":"Def Leppard","title":"Hysteria (carol edit)","yearOfRelease":1987,"genre":"rock"}'
```

### Why this shows ACL (and not just ownership checks)

- Same object (`album 7`) has different permissions per principal.
- Rights are granted at runtime and stored in ACL tables.
- A second album id can have a different permission matrix for the same users.

### Example scenario

Alice owns album `7` and grants:

- Bob: `READ`
- Carol: `WRITE`

Use two share calls against the same object id:

```bash
curl -u alice:password -X POST "http://localhost:8080/api/albums/7/share?user=bob&perm=READ"
curl -u alice:password -X POST "http://localhost:8080/api/albums/7/share?user=carol&perm=WRITE"
```

Then verify behavior on that same album:

```bash
# Bob can read album 7
curl -u bob:password "http://localhost:8080/api/albums/7"

# Bob cannot write album 7 (expected 403)
curl -u bob:password -X PUT "http://localhost:8080/api/albums/7" \
	-H "Content-Type: application/json" \
	-d '{"artist":"Def Leppard","title":"Hysteria","yearOfRelease":1987,"genre":"rock"}'

# Carol can write album 7
curl -u carol:password -X PUT "http://localhost:8080/api/albums/7" \
	-H "Content-Type: application/json" \
	-d '{"artist":"Def Leppard","title":"Hysteria (remaster)","yearOfRelease":1987,"genre":"rock"}'

# Carol may still be denied read if only WRITE was granted (depends on ACL entries)
curl -u carol:password "http://localhost:8080/api/albums/7"
```

### Item-level endpoints used by ACL checks

- `GET /api/albums/{id}` requires `READ` on that album id
- `PUT /api/albums/{id}` requires `WRITE` on that album id
- `DELETE /api/albums/{id}` requires `DELETE` on that album id
- `POST /api/albums/{id}/share` requires `ADMINISTRATION` on that album id