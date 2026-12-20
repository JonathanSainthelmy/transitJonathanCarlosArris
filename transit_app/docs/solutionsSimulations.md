1- sans-uber: Les chauffeurs d'uber et les clients hors réseau. Il ne s'agit pas d'une bonne nouvelle pour tout le monde,car les clients hors réseau perdent quand même leur moyen de transport

2- Ville-dense: La réduction de city.intersectionSpacing de 150 à 100 pixels permet de placer davantage d'intersections dans la même superficie, donc il y a plus de noeuds dans la simulation. Par défaut, on a généré 811 noeuds, puis il y a eu 1178 noeuds dans la simulation de la "ville-dense". Selon les résultats du tableau en dessous, la plus grande différence noté est le nombre de clients en attente qui est plus élevé en ¨ville-dense¨ (default: 30, ville-dense: 44). Ce changement peut conclure que, comme la ville détient plus de noeuds et plus petit en taille, il y a plus de clients présents en attente que l'autre simulation.

3- Stress-test: Le moteur, après un certain, commence à avoir des petits arrêts ou ralentissement, le plus longtemps que je laisse roullé le système. La partie du code qui est en train de ralentir la lecture du transit doit se trouver dans la classe Uber, plus spécifiquement la méthode claimNearestRequest, parce que c'est là que chaque Uber tri les demandes disponibles de transporter les clients, et, plus la file d'attente s'agrandit, plus le moteur commence à prendre plus de volume de mémoire et temps pour gérer les clients.

| Scénario | Heure simulée | En attente (bus / Uber) | Bus FULL | Attente moyenne | Trajet porte-à-porte | Prix moyen d'un trajet | Rythme du moteur en ×16 |
|----------|---------------|-------------------------|----------|-----------------|----------------------|------------------------|-------------------------|
| defaut   | 16:25 | 30 | 1 | 27.1 min | 91.7 min | 5,72$ | 320 ticks/s |
| ville-dense | 16:25 | 44 | 0 | 27.3 min | 91.1 min | 5,50$ | 320 ticks/s |
| stress-test | 16:25 | 1005 | 0 | 12.8 min | 81.6 min | 5,34$ | 320 ticks/s |


Les limites du modèle du transit:




