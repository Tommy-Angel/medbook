# Conflit de fusion documente

**Branches :** `feature/MED-8-planning-filtres` et `feature/MED-9-erreurs`, creees toutes les deux depuis `develop` apres le merge de MED-5.

**Fichier :** `src/main/resources/application.yml`

MED-8 ajoute la configuration Swagger (`springdoc`) en fin de fichier. MED-9 ajoute le niveau de log du package `ma.upf.info5.medbook` (`logging`), au meme endroit. MED-8 est fusionnee en premier, la fusion de MED-9 s'arrete :

```
$ git merge --no-ff feature/MED-9-erreurs
Auto-merging src/main/resources/application.yml
CONFLICT (content): Merge conflict in src/main/resources/application.yml
Automatic merge failed; fix conflicts and then commit the result.
```

```yaml
<<<<<<< HEAD
springdoc:
  swagger-ui:
    path: /swagger-ui.html
    operations-sorter: method
=======
logging:
  level:
    ma.upf.info5.medbook: INFO
>>>>>>> feature/MED-9-erreurs
```

**Resolution :** les deux sections sont independantes, on garde les deux (springdoc puis logging), on supprime les marqueurs, puis :

```
git add src/main/resources/application.yml
git commit        # message du merge complete avec l'explication
mvn test          # verification avant push
```

Le commit de fusion garde l'explication (`git log --merges`).
