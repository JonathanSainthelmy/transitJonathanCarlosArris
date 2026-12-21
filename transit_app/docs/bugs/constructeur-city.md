# Bug : erreur de compilation du constructeur Settings.City

**Trouvé par** : Arris 
**Corrigé par** : Arris
**Commit de la correction** : ajout test question 15

## Symptôme

Après l'ajout du paramètre `roadLayout` dans le record `Settings.City`, le projet ne compilait plus.

Le compilateur affichait l'erreur suivante :

`constructor City cannot be applied to given types`

Il indiquait que le constructeur attendait cinq paramètres, mais qu'un appel n'en fournissait que quatre.

## Étapes pour reproduire

1. Ajouter le paramètre `roadLayout` dans le record `Settings.City`.
2. Compiler le projet.
3. Observer l'erreur dans `MapGeneratorTest.java`.

## Résultat attendu / obtenu

**Résultat attendu :** le projet compile sans erreur.

**Résultat obtenu :** une erreur de compilation apparaît parce qu'un appel au constructeur utilise seulement quatre paramètres.

## Recherche

J'ai utilisé la recherche globale d'IntelliJ avec `Ctrl + Shift + F` pour trouver les occurrences de `new Settings.City(`.

J'ai trouvé un appel qui ne contenait pas le nouveau paramètre `roadLayout`.

## Cause

Le record `Settings.City` avait été modifié pour recevoir cinq paramètres :

- `width`
- `height`
- `intersectionSpacing`
- `busLines`
- `roadLayout`

Cependant, un ancien appel au constructeur utilisait encore seulement quatre paramètres.

## Correction

J'ai ajouté le cinquième paramètre à l'appel concerné :

```java
Settings.City smaller = new Settings.City(
        1600,
        1000,
        CITY.intersectionSpacing(),
        3,
        "organique"
);
```

La valeur `"organique"` permet de conserver le mode de génération de routes par défaut.

## Test de non-régression

J'ai relancé tous les tests JUnit du projet après la correction.

Tous les tests sont passés avec succès. Le projet compile maintenant correctement.