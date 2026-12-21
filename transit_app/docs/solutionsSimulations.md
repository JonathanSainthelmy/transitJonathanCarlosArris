1- sans-uber: Les chauffeurs d'uber et les clients hors réseau. Il ne s'agit pas d'une bonne nouvelle pour tout le monde,car les clients hors réseau perdent quand même leur moyen de transport

2- Ville-dense: La réduction de city.intersectionSpacing de 150 à 100 pixels permet de placer davantage d'intersections dans la même superficie, donc il y a plus de noeuds dans la simulation. Par défaut, on a généré 811 noeuds, puis il y a eu 1178 noeuds dans la simulation de la "ville-dense". Selon les résultats du tableau en dessous, la plus grande différence noté est le nombre de clients en attente qui est plus élevé en ¨ville-dense¨ (default: 30, ville-dense: 44). Ce changement peut conclure que, comme la ville détient plus de noeuds et plus petit en taille, il y a plus de clients présents en attente que l'autre simulation.

3- Stress-test: Le moteur, après un certain, commence à avoir des petits arrêts ou ralentissement, le plus longtemps que je laisse roullé le système. La partie du code qui est en train de ralentir la lecture du transit doit se trouver dans la classe Uber, plus spécifiquement la méthode claimNearestRequest, parce que c'est là que chaque Uber tri les demandes disponibles de transporter les clients, et, plus la file d'attente s'agrandit, plus le moteur commence à prendre plus de volume de mémoire et temps pour gérer les clients.

| Scénario | Heure simulée | En attente (bus / Uber) | Bus FULL | Attente moyenne | Trajet porte-à-porte | Prix moyen d'un trajet | Rythme du moteur en ×16 |
|----------|---------------|-------------------------|----------|-----------------|----------------------|------------------------|-------------------------|
| defaut   | 16:25 | 30 | 1 | 27.1 min | 91.7 min | 5,72$ | 320 ticks/s |
| ville-dense | 16:25 | 44 | 0 | 27.3 min | 91.1 min | 5,50$ | 320 ticks/s |
| stress-test | 16:25 | 1005 | 0 | 12.8 min | 81.6 min | 5,34$ | 320 ticks/s |


Les limites du modèle du transit:

| Limite du modèle | Ce qui cache | Amélioration possible |
|----------|---------------|-------------------------|
| Temps d'arrêt des bus constant   | Un bus qui embarque un seul client reste arrêté aussi longtemps qu'un bus qui en embarque plusieurs. Les durées des trajets peuvent donc être sous-estimées dans les scénarios très fréquentés. | Calculer le temps d'arrêt selon le nombre de passagers qui montent et descendent. |
| Absence de coûts d'exploitation | La simulation comptabilise les recettes, mais pas les dépenses liées au carburant, aux chauffeurs et à l'entretien. On ne peut donc pas conclure qu'augmenter le nombre de véhicules est économiquement rentable. | Ajouter des coûts fixes et variables pour chaque véhicule afin de calculer la rentabilité du réseau. |
| Absence de rues à sens unique | Les véhicules peuvent emprunter les routes dans les deux directions, ce qui simplifie les déplacements et peut réduire artificiellement la durée des itinéraires. | Utiliser un graphe orienté permettant de représenter les rues à sens unique et les restrictions de circulation. |

Réponses envers l'exploration:

Engine - le moteur: 1. Dans la méthode tick() dans la simulation(transit_app/src/main/java/com.transit/engine/Simulation.tick()) en commentaire, on note 4 phases qui fait avancer le temps en unité. La phase 1 correspond au déplacement du bus et l'actualisation de ses arrêts pas à pas. Ensuite, la phase 2 correspond au déplacement des Uber et l'attribution des clients dans ceux-ci qui forme un parallèle entre eux afin de se disputer les demandes ouvertes. La phase 3 est le moment dont les clients montent et descendent des transports qui est roulé aussi en parallèle afin de pouvoir traiter les deux actions en un. Enfin, la phase 4 s'occupe du bilan des actions de tous les clients un par un qui est esuite envoyer à la classe snapshot pour afficher les résultats. Les Ubers et les clients sont traités en parallèle pour répartir leur travail entre plusieurs threads pour trier les variations.

2. Dans Simulation.run(), la partie ¨System.nanoTime()¨ planifie le prochain tick, puis dans le thread, on calcule le moment prévu du prochain tick pour le remplacer par le prochain tick suivant. 
Quand la simulation prend du retard, qui est conservé dans MAX_LAG_NANOS comme limiteur de 250 millisecondes, la simulation abandonne le retard accumulé dans son calendrier et réinitialise ¨nextTick¨ à l'heure actuelle, plutôt que de continuer à essayer de rattraper ce retard.

3. Le rythme du moteur est mesuré par ¨DashboardPanel.refresh()¨ dans le dossier ¨ui¨ qui est pris en charge avec ¨simulation.snapshot()¨ afin de géré le rythme du moteur par la première condition if. Le calcul résume: Rythme = Nombre de ticks réalisés/Temps réel écoulé en secondes. Un rythme sous la cible signifie que le moteur ne parvients plus à effectuer tous les calculs dans le temps prévu.

4. Après avoir simuler le point d'arrêt dans customer.update, le debugger ne s'est pas arrêter, par contre, en le plaçant dans boardIfPossible, je contaste les threads suivant: simulation-engine, AWT-EventQueue-0, ForkJoinPool.commonPool-worker-(1 à 4), TimerQueue, etc... Simulation-engine exécute de code du Customer.update en principe au moment de l'arrêt.

5.

| Structure | Threads qui écrivent | Threads qui lisent | Protection |
|----------|---------------|-------------------------|----------|
| Bus.passengers | Threads traitant les clients | Threads des clients et moteur lors du snapshot | AtomicInteger |
| Customer.state | Threads traitant les clients et les Uber | Threads des clients, des Uber et moteur | AtomicReference<State> |
| Compteurs de Metrics | Moteur et threads des clients/Uber | Moteur lors de la capture des statistiques | LongAdder |
| Simulation.snapshot | Moteur, après chaque tick | Thread graphique EDT | volatile et immuabilité |
| vitesse snapshot(.speed) | EDT, lors d'un clic sur la vitesse | Moteur et EDT | volatile |
| pause snapshot(.paused) | EDT, lors d'un clic sur Pause/Reprendre | Moteur et EDT | volatile |

6. Le mot-clé volatile est suffisant, car il garantit que l'interface graphique voit le nouveau Snapshot, tandis que son immuabilité garantit que ses données ne changent pas pendant la lecture. Sans volatile, l'interface pourrait afficher des données périmées, et si le Snapshot était modifiable, elle pourrait afficher des données incohérentes.

Ui - l'interface: 1. La ville est dessinée une seule fois et conservée en mémoire dans un ¨BufferedImage¨, car les routes, les intersections et les lignes de bus ne changent pas pendant la simulation. L'image est régénérée uniquement lorsque la taille du panneau change. Si les 1 000 tronçons étaient redessinés 60 fois par seconde, cela représenterait 60 000 opérations de dessin de tronçons par seconde, ce qui augmenterait inutilement l'utilisation du processeur et pourrait ralentir l'interface graphique. 

2. ¨SimulationPanel¨ utilise une interpolation linéaire entre la position précédente et la position actuelle des véhicules. La variable ¨alpha¨ représente la proportion du déplacement à afficher entre deux ticks. Cela permet de rendre les mouvements fluides malgré les 20 ticks par seconde du moteur. Le calcul se fait dans la méthode ¨drawVehicules()¨ qui fait le calcul mathématique ¨(double) (System.nanoTime() - snapshot.publishedAtNanos()) / snapshot.tickPeriodNanos(), 0.0, 1.0¨.

3. La méthode ¨DashboardPanel.refresh()¨ est appelée par un minuteur Swing (¨Timer¨) créé dans la classe ¨MainWindow¨. Elle s'exécute sur le thread ¨AWT-EventQueue-0¨, aussi appelé EDT, toutes les 16 millisecondes environ, soit approximativement 60 fois par seconde. Cela permet d'actualiser régulièrement les statistiques sans interrompre le moteur de simulation.

4. Pour ajouter une nouvelle statistique, je commencerais par enregistrer et calculer sa valeur dans la classe Metrics. Ensuite, je récupérerais cette valeur dans la méthode Snapshot.capture() et je l'ajouterais au record Snapshot.Stats. Finalement, je l'afficherais dans la méthode StudentPanel.refresh(). Cette démarche permet de conserver la séparation entre le moteur et l'interface graphique, tout en évitant les accès directs aux données modifiables du moteur.

Map - la génération et SQLite: 1. L'échantillonnage de Poisson consiste à générer aléatoirement des points représentant les intersections de la ville. Chaque nouveau point est accepté uniquement s'il respecte la distance minimale définie par ¨city.intersectionSpacing¨ par rapport à toutes les intersections existantes. Les intersections ne forment donc pas d'amas, car elles ne peuvent pas être trop proches les unes des autres.

2. La méthode ¨RoadLayout.gabrielGraph()¨ relie deux intersections si aucun autre point ne se trouve à l'intérieur du cercle dont ces deux intersections forment le diamètre. Le test ¨graphIsConnected()¨ vérifie que tous les nœuds du réseau routier sont accessibles en effectuant un parcours en largeur (algorithme BFS) à partir du nœud 0, puis en comparant le nombre de nœuds visités au nombre total de nœuds. Le test ¨roadsNeverCrossOutsideIntersections()¨ compare chaque paire de tronçons ne partageant aucun nœud commun afin de vérifier, à l'aide de la méthode ¨properlyIntersect()¨, qu'ils ne se croisent pas transversalement. Ces deux tests permettent de vérifier que le réseau routier est connexe et que les routes ne se croisent pas en dehors des intersections prévues.

3. La base de données transit.db est régénérée lorsqu'elle n'existe pas ou lorsque les paramètres de génération de la ville changent, comme ses dimensions, sa densité, son nombre de lignes de bus, sa graine aléatoire ou la version du schéma. L'empreinte est une chaîne de caractères stockée dans la table meta qui identifie ces paramètres. La méthode ¨MapStore.loadOrGenerate()¨ compare l'empreinte actuelle à celle enregistrée afin de déterminer si une nouvelle carte doit être générée.

4. La carte est chargée depuis SQLite au démarrage et conservée en mémoire vive dans un objet ¨CityMap¨. Le moteur peut ainsi accéder directement aux nœuds, aux arêtes et aux lignes de bus sans effectuer de requêtes SQL à chaque tick. Cette approche réduit les opérations d'entrée-sortie, améliore les performances et permet au moteur de maintenir plus facilement son rythme de simulation, notamment en vitesse ×16.

Questions transversales: 1. Aucune flèche ne remonte vers le paquetage ui, parce que l'interface graphique dépend du moteur de simulation, mais le moteur ne dépend pas de l'interface graphique. Cette séparation des responsabilités respecte le principe des dépendances à sens unique et permet d'exécuter, de modifier et de tester le moteur indépendamment de l'interface graphique.

2. Je trouve que la classe ¨TripPlanner¨ est bien écrite, car elle possède une seule responsabilité, qui est la planification des trajets. Ses méthodes portent des noms explicites, comme ¨planByBus()¨ et ¨toRides()¨. Elle respecte également la séparation des responsabilités en déléguant la construction du graphe à ¨BusNetwork¨ et la recherche du plus court chemin à ¨ShortestPath¨. Puis, la classe ¨Customer¨ est plus difficile à lire, car elle gère plusieurs comportements, comme les états du client, les montées et descentes, les correspondances, les paiements et la concurrence. Malgré des noms de méthodes explicites, la quantité d'interactions avec les autres classes rend son fonctionnement plus difficile à comprendre. Une amélioration possible serait de séparer les comportements propres à chaque mode de transport.

3. Pour ajouter un troisième mode de transport, il faudrait créer les classes ¨Bike¨, ¨BikeRide¨ et ¨BikeStation¨ pour représenter les vélos, leurs trajets et leurs stations. Il faudrait modifier ¨Ride¨, ¨Customer¨, ¨TripPlanner¨ et ¨CustomerSpawner¨ pour intégrer ce nouveau mode de déplacement, ainsi que ¨Simulation¨ pour gérer les vélos à chaque tick. Enfin, il faudrait adapter ¨CityMap¨, ¨Settings¨, ¨Fares¨, ¨Metrics¨, ¨Snapshot¨, ¨CustomerView¨, ¨VehicleView¨, ¨VehicleRenderer¨ et ¨SimulationPanel¨ afin de gérer les stations, les paramètres, les tarifs, les statistiques et l'affichage des vélos.

Questions faites:

3. Pourquoi ce calcul se fait-il dans Snapshot.capture (thread du moteur) et pas dans l'interface ? R: Le calcul se fait dans Snapshot.capture() sur le thread du moteur afin de garantir que les statistiques correspondent à un état cohérent de la simulation. Cela permet également d'éviter des calculs répétitifs lors du rafraîchissement de l'interface graphique et de respecter la séparation des responsabilités entre le moteur et l'affichage.

Pourquoi « somme des passagers ÷ somme des places » et pas « moyenne des taux de chaque bus » ? (Ces deux calculs donnent-ils le même résultat ?) R: La division de la somme des passagers par la somme des places permet de tenir compte de la capacité de chaque bus. À l'inverse, la moyenne des taux individuels donne la même importance à chaque bus, indépendamment de sa capacité. Les deux calculs donnent le même résultat lorsque tous les bus ont la même capacité, mais peuvent donner des résultats différents lorsque leurs capacités varient.

Justification: J'ai utilisé la structure de données List<VehicleView> pour parcourir les véhicules et sélectionner uniquement les bus. Un seul parcours permet de calculer la somme des passagers, la somme des places et d'identifier le bus le plus chargé. Le taux d'occupation global tient compte de la capacité de chaque bus, contrairement à la moyenne des taux individuels. Le calcul est effectué dans Snapshot.capture() afin de transmettre des statistiques cohérentes à l'interface graphique. La complexité temporelle est O(n), puisque chaque véhicule est parcouru une seule fois. La complexité spatiale supplémentaire est O(1), car seul un nombre fixe de variables est utilisé.

Signé: Carlos Herrera-Goya

7. combien de paires au maximum ? Combien de mémoire ? Le cache doit-il être thread-safe ici (qui appelle planByBus, et sur quel thread) ? Mesurez le gain : temps passé dans planByBus sur 10 000 appels, avant et après. R: Avec 51 arrêts, le cache peut contenir au maximum 2 550 paires distinctes, puisque l'arrêt de départ doit être différent de celui d'arrivée. Le cache peut mémoriser jusqu'à 2 550 paires d'arrêts, chacune associée à une liste d'itinéraires List<BusRide>. Sa complexité spatiale est de O(P × L), où P représente le nombre de paires mémorisées et L le nombre maximal de segments par itinéraire. Le cache n'a pas besoin d'être thread-safe dans cette simulation. La méthode planByBus() est appelée par CustomerSpawner lors de la création de nouveaux clients, sur le thread simulation-engine. Cette phase est exécutée séquentiellement, donc aucun accès simultané au cache n'est effectué par plusieurs threads. L'utilisation d'un HashMap classique est donc suffisante, sans nécessiter de ConcurrentHashMap. Sur 10000 appels à "planByBus()", avant: 166,9208 ms, après: 75,7731 ms. L'exécution est d'environ 2,20 fois plus rapide avec le cache. Complexité: 0(P * L)

Signé: Carlos Herrera-Goya

13. Pourquoi la fin de invokeAll() garantit-elle la visibilité des écritures (happens-before) ? R: "invokeAll()" bloque le thread du moteur jusqu'à la fin de toutes les tâches parallèles. La récupération de chaque résultat avec "Future.get()" garantit également que les écritures effectuées par les threads de travail sont visibles par le moteur. Cela permet de commencer la phase suivante avec des données à jour, sans chevauchement entre les phases.
Pourquoi davantage de threads ne signifie-t-il pas toujours de meilleures performances ? R: L'augmentation du nombre de threads permet de répartir le travail, mais entraîne également des coûts de synchronisation, de gestion des tâches et de contention sur les ressources partagées. De plus, certaines phases du moteur restent séquentielles et le rythme maximal visé en ×16 est de 320 ticks/s.
J'ai utilisé un ExecutorService à taille fixe pour contrôler le nombre de threads exécutant les phases parallèles de la simulation. Les listes d'agents sont divisées en tranches à l'aide de subList(), puis traitées par des tâches Callable. La méthode invokeAll() synchronise la fin des tâches avant de passer à la phase suivante. La complexité temporelle du parcours des agents est de O(C + U), avec C le nombre de clients et U le nombre d'Uber, sans compter leurs calculs internes. Dans des conditions idéales, ce travail peut être réparti entre N threads. La complexité spatiale supplémentaire est de O(N) pour la gestion des tâches et des threads.

Test de 1 thread dans stress-test(engine.workerThreads): heure: 16:28 et rythme: 319,4 ticks/s
Test de 2 threads dans stress-test(engine.workerThreads): heure: 16:35 et rythme: 322,6 ticks/s
Test de 4 threads dans stress-test(engine.workerThreads): heure: 16:25 et rythme: 321,4 ticks/s
Test de 8 threads dans stress-test(engine.workerThreads): heure: 16:42 et rythme: 319,6 ticks/s

Bref, les quatre tests démontrent que le rythme restera autour de 320 ticks/s malgré le changement du nombre de threads.

Signé: Carlos Herrera-Goya



Pourquoi la ville est-elle stockée en listes d'adjacence plutôt qu'en matrice d'adjacence ? Comparez la mémoire des deux pour 811 nœuds et environ 900 tronçons. R: La ville est un graphe creux : avec 811 nœuds et 917 tronçons, il n'existe que 917 arêtes parmi les 811 × 810 / 2 = 328 455 paires de nœuds possibles, soit environ 0,3 %, et chaque nœud n'a que 2,3 voisins en moyenne. Une matrice d'adjacence réserverait une case pour chacune des 811 × 811 = 657 721 paires : environ 660 Ko avec un boolean[][] (1 octet par case) ou 2,6 Mo avec un int[][], presque toutes remplies de zéros. Les listes d'adjacence int[][] ne mémorisent que les voisins réels : chaque tronçon apparaît deux fois (une fois à chaque extrémité), donc 2 × 917 = 1 834 entiers, soit environ 7 Ko, auxquels s'ajoutent les en-têtes des 811 petits tableaux, pour un total d'environ 25 Ko, soit près de 30 fois moins qu'une matrice de boolean. Le temps compte aussi : avec les listes, connaître le degré d'un nœud est immédiat (neighbors(id).length, en O(1)) et parcourir ses voisins coûte O(degré), alors qu'avec une matrice il faut balayer toute une ligne de 811 cases (O(n)). Un parcours complet du graphe coûte donc O(n + t) avec les listes et O(n²) avec la matrice.

Justification: J'ai ajouté à CityMap la méthode portrait(), qui renvoie un record Portrait (degré moyen, intersection la plus connectée avec son degré, nombre de culs-de-sac). Elle fait un seul parcours de intersectionIds() et lit le degré de chaque intersection avec neighbors(id).length, ce qui coûte O(1) par intersection. La complexité temporelle est donc O(I), où I est le nombre d'intersections, et la complexité spatiale supplémentaire est O(1) : trois compteurs et le record retourné. Je ne compte que les intersections, car un point de route a toujours deux voisins : les compter ferait baisser le degré moyen et fausserait le portrait. Les cas limites sont couverts : une carte sans intersection donne un degré moyen de 0 et l'identifiant -1 plutôt qu'une division par zéro. Vérification à la main sur TestMaps.street() : les intersections 0, 2, 3 et 4 ont 1, 3, 1 et 1 voisins, donc un degré moyen de 1,5, l'intersection 2 comme plus connectée (3 voisins) et 3 culs-de-sac ; le test CityMapTest confirme ces valeurs. Dans la ville par défaut, la console affiche au démarrage : degré moyen 4,65, intersection la plus connectée 14 (7 voisins), 0 cul-de-sac.

Signé: Jonathan Sainthelmy

Pourquoi la file donne-t-elle les nœuds dans l'ordre de leur distance ? Complexité en fonction du nombre de nœuds et de tronçons. R: La file ArrayDeque est une file FIFO : le premier nœud entré est le premier sorti. Au départ elle contient seulement le nœud de départ (distance 0). Quand on retire un nœud à la distance d, on ajoute ses voisins non visités à la distance d + 1, donc derrière tous les nœuds déjà présents. À tout moment, la file contient d'abord des nœuds à la distance d, puis des nœuds à la distance d + 1, et jamais plus de deux distances différentes. Tous les nœuds à la distance d sont donc sortis avant le premier nœud à la distance d + 1, et la distance trouvée pour un nœud est la plus courte, puisque la première fois qu'on l'atteint, c'est par le niveau le plus proche. Chaque nœud entre dans la file une seule fois, car on le marque dès qu'on l'ajoute (sa distance cesse alors d'être -1), et chaque tronçon est regardé deux fois, une fois depuis chacune de ses extrémités. La complexité est donc O(N + T) en temps, soit environ 811 + 2 × 917 = 2 645 opérations pour la ville par défaut, et O(N) en mémoire pour le tableau de distances et la file.

Justification: J'ai créé la classe trip/ServiceArea. distancesFrom(map, start) fait le BFS et renvoie un int[] où -1 veut dire « non atteint » : le même tableau sert de distance et de « déjà visité », ce qui évite un HashSet. J'ai choisi une ArrayDeque comme file, car ajouter à la fin et retirer au début sont en O(1) sans allocation de maillons, contrairement à LinkedList ; une PriorityQueue (en O(log n) par opération) serait inutile, puisque tous les tronçons coûtent une minute, et une pile (parcours en profondeur) ne donne pas les plus courtes distances. busiestStop(map) choisit l'arrêt desservi par le plus de lignes (map.linesAt(id).size(), le plus petit numéro en cas d'égalité) et intersectionsWithin(...) compte les intersections à K tronçons ou moins (K = SERVICE_AREA_MINUTES = 10, une constante nommée). Les points de route sont atteints par le BFS mais ne sont pas comptés dans le résultat. Le calcul est fait une seule fois, dans le constructeur de StudentPanel, car la ville ne change jamais, et la boîte « Vos fonctionnalités » affiche : « Zone de 10 min autour de l'arrêt 1 : 16 intersections » dans la ville par défaut. Vérification sur TestMaps.street() depuis le nœud 0 : distances 0, 1, 2, 3 et 3, comme dans la Javadoc ; avec K = 0, la zone ne contient que l'arrêt de départ (ServiceAreaTest). Piège évité : marquer le nœud quand on l'ajoute à la file, et non quand on le retire, sinon il pourrait entrer plusieurs fois dans la file.

Signé: Jonathan Sainthelmy

Pourquoi le BFS trouve-t-il un plus court chemin seulement quand toutes les arêtes ont le même coût ? Donnez un petit exemple où il se tromperait avec des coûts différents. Comparez la complexité du BFS et de Dijkstra, et mesurez le temps de 1 000 routes au hasard avec chacun. R: Le BFS explore le graphe par nombre de tronçons : le premier chemin qui atteint la destination est celui qui en compte le moins. Quand chaque tronçon coûte exactement une minute, le moins de tronçons est aussi le moins de minutes, donc c'est un plus court chemin. Si les coûts diffèrent, « le moins de tronçons » n'est plus « le moins cher ». Exemple : trois nœuds A, B et C avec un tronçon direct A–B qui coûte 10 minutes, un tronçon A–C de 1 minute et un tronçon C–B de 1 minute. Le BFS retourne A → B (1 tronçon, mais 10 minutes), alors que le chemin le plus rapide est A → C → B (2 tronçons, 2 minutes). Dijkstra ne se trompe pas, car il avance toujours vers le nœud qui a le coût cumulé le plus faible, grâce à sa file de priorité. En complexité, le BFS est en O(N + T), alors que Dijkstra avec un tas binaire (PriorityQueue) est en O((N + T) log N), à cause du coût O(log N) de chaque insertion et retrait. Mesure de 1 000 routes entre des nœuds choisis au hasard dans la ville par défaut (après échauffement) : environ 12 ms avec le BFS contre environ 148 ms avec Dijkstra, soit à peu près 12 fois plus rapide. Une partie de cet écart vient aussi du fait que ShortestPath est générique et crée des objets Step à chaque voisin, ce que le BFS évite avec de simples tableaux d'entiers.

Justification: J'ai écrit Roads.bfsRoute(map, from, to) : un BFS avec une ArrayDeque qui s'arrête dès que la destination est atteinte. Le tableau previous[] joue deux rôles : il marque les nœuds déjà visités (-1 veut dire « pas encore visité », marqué à l'ajout dans la file) et il retient le prédécesseur de chaque nœud, c'est-à-dire le nœud d'où on l'a atteint. La méthode pathFromPredecessors remonte ensuite ces prédécesseurs de la destination jusqu'au départ, puis inverse la liste avec Collections.reverse, pour obtenir le chemin de from à to, les deux inclus, comme avant. Roads.fastestRoute appelle maintenant bfsRoute, donc les Uber l'utilisent automatiquement. La complexité est O(N + T) en temps et O(N) en mémoire, et la reconstruction coûte O(longueur du chemin). Cas limites : from == to renvoie [from] et une destination inatteignable lance une NoSuchElementException, comme l'orElseThrow de Dijkstra. Vérification : sur TestMaps.street(), la route de 4 à 0 est 4 → 2 → 1 → 0, et sur 100 trajets au hasard (graine fixe), le chemin du BFS a toujours le même nombre de nœuds que celui de Dijkstra (RoadsTest) ; la simulation tourne normalement avec les Uber sur le BFS.

Signé: Jonathan Sainthelmy

Trip - les trajets: 1. Un ¨Boarding¨ est un record ¨Boarding(int stop, int line)¨ dans ¨BusNetwork¨ : « être à cet arrêt, sur cette ligne ». Dans ¨BusNetwork¨, ¨addRides¨ relie deux Boarding de la même ligne (arrêt précédent/suivant, avec le temps de trajet et la minute d'arrêt) et ¨addTransfers¨ relie, à un même arrêt, chaque ligne aux autres avec le coût ¨transferMinutes¨. Si le nœud était seulement l'arrêt, Dijkstra ne saurait pas sur quelle ligne est le client et ne pourrait pas compter la correspondance. Exemple : de A à C, la ligne 1 va directement en 10 min, ou la ligne 2 (A→B, 3 min) puis la ligne 3 (B→C, 3 min) avec 5 min de correspondance. Avec des nœuds « arrêt », on trouverait 6 min et on choisirait le mauvais trajet. Avec ¨Boarding¨, 3 + 5 + 3 = 11 min, donc la ligne directe gagne.

2. ¨TripPlanner.planByBus¨ appelle ¨ShortestPath.find¨ (Dijkstra sur ¨BusNetwork¨), qui retourne un chemin de Boarding. ¨toRides¨ le parcourt une seule fois en gardant ¨rideStart¨, le Boarding où la course courante a commencé. Quand ¨current.line() != previous.line()¨, c'est une correspondance : on ajoute ¨new BusRide(previous.line(), rideStart.stop(), previous.stop())¨ et ¨rideStart = current¨. À la fin, on ajoute la dernière course avec ¨path.getLast()¨. Les arrêts consécutifs d'une même ligne sont regroupés en une seule ¨BusRide¨ : une course par ligne empruntée (complexité O(n)).

3. ¨Ride¨ est ¨sealed¨ avec ¨permits BusRide, UberRide¨ : le compilateur connaît toutes les implémentations. Le ¨switch¨ sur ¨c.currentRide()¨ dans ¨Snapshot¨ n'a pas besoin de ¨default¨ : il est exhaustif, et si on ajoutait un nouveau type de course, le code ne compilerait plus tant que le nouveau cas n'est pas traité. Aucun cas ne peut être oublié en silence.

4. Les montants sont additionnés très souvent (¨paidCents¨, ¨Metrics.busRevenueCents¨). Un ¨double¨ ne représente pas exactement 0,1 ou 0,35 (0.1 + 0.2 donne 0.30000000000000004), donc les totaux seraient faux et les comparaisons avec ¨==¨ échoueraient. En ¨long¨ de cents, l'addition est exacte, et ¨Fares.cents()¨ n'arrondit qu'une seule fois avec ¨Math.round¨.

Agent - les acteurs: 1. Dans ¨Bus.update¨, si ¨movement.isIdle()¨ et que ¨dwellTicksLeft > 0¨, le bus attend. Sinon il appelle ¨departToNextNode()¨. Si ¨index + direction¨ sort des limites de la liste de nœuds, il est au terminus : ¨direction = -direction¨ (demi-tour), puis ¨movement.headTo(...)¨. Quand ¨movement.step()¨ termine un tronçon, ¨index += direction¨, et si le nœud est un arrêt, ¨dwellTicksLeft¨ est remis à ¨Time.STOP_DWELL_TICKS¨. Le bus fait donc des allers-retours sans fin.

2. États de ¨Customer¨ : WAITING → IN_TRANSIT → ARRIVED, avec WAITING → ASSIGNED → IN_TRANSIT pour un Uber, et IN_TRANSIT → WAITING quand il y a une correspondance (¨finishRide¨ fait ¨rideIndex++¨). WAITING → IN_TRANSIT (bus) : ¨tryToBoard¨, appelé par le client. WAITING → ASSIGNED : ¨tryClaim()¨, appelé par un Uber. ASSIGNED → IN_TRANSIT : ¨pickedUp()¨, par l'Uber. IN_TRANSIT → ARRIVED ou WAITING : ¨finishRide¨, appelé par le client pour le bus (¨getOffAtLastStop¨) et par l'Uber pour l'Uber (¨droppedOff¨).

3. ¨Bus¨ et ¨Uber¨ ont chacun un champ ¨Movement¨ et lui délèguent ¨headTo¨, ¨step¨, ¨x()¨ et ¨y()¨. Avec un héritage, ils partageraient une classe mère ¨Vehicle¨ alors que leur comportement est très différent (itinéraire fixe contre courses à la demande). La composition permet de réutiliser le déplacement sans lier les classes, et de tester ¨Movement¨ seul. Ils ne partagent que l'interface ¨Agent¨.

4. ¨tryBoard()¨ lit ¨seated = passengers.get()¨, retourne false si plein, sinon essaie ¨compareAndSet(seated, seated + 1)¨. Si un autre thread a changé la valeur entre-temps, le CAS échoue et la boucle recommence avec la nouvelle valeur. Avec ¨if (passengers < capacity) passengers++;¨, capacité 3 et 2 passagers : le client A lit 2 (2 < 3, OK), le client B lit aussi 2 (OK, A n'a pas encore écrit), A écrit 3, B écrit 3. Les deux ont une place, mais le compteur dit 3 au lieu de 4 : le bus dépasse sa capacité et une place est perdue. ¨BoardingRaceTest¨ vérifie cela.

5. ¨tryClaim()¨ fait ¨state.compareAndSet(WAITING, ASSIGNED)¨ sur un ¨AtomicReference¨. Si deux Uber voient WAITING, le premier CAS réussit et passe l'état à ASSIGNED, le second voit que l'état n'est plus WAITING, retourne false, et ¨claimNearestRequest¨ essaie le client suivant. Exactement un Uber gagne. Sans CAS, les deux liraient WAITING et iraient chercher le même client.

6. ¨VehicleView¨ et ¨CustomerView¨ sont des records immuables : une photo de l'état à la fin d'un tick. Le thread de l'interface dessine pendant que le moteur modifie ¨Bus¨ (index, ¨Movement¨, passagers) sur un autre thread : lire ¨Bus¨ directement donnerait des données à moitié mises à jour. Avec des vues immuables publiées dans ¨Simulation.snapshot¨ (volatile), l'interface voit toujours un état cohérent, sans verrou, et ne peut rien modifier.

Metrics - les compteurs: 1. ¨counter++¨ sur un ¨long¨ n'est pas atomique, c'est trois étapes : lire, ajouter 1, écrire. T1 lit 10, T2 lit 10, T1 écrit 11, T2 écrit 11 : deux incréments, mais le compteur n'a augmenté que de 1. Une mise à jour est perdue. Dans le projet, les clients appellent ¨recordBoarding¨, ¨recordDelivery¨ etc. en parallèle.

2. ¨AtomicLong¨ utilise un seul CAS sur une seule variable : avec beaucoup de threads qui écrivent, ils se disputent la même case et réessayent. ¨LongAdder¨ répartit les écritures sur plusieurs cellules et les additionne seulement dans ¨sum()¨. Chez nous, il y a beaucoup d'écritures et peu de lectures, donc ¨LongAdder¨ est plus rapide. ¨AtomicLong¨ est meilleur quand il faut une valeur exacte à chaque opération ou un CAS conditionnel, par exemple ¨accumulateAndGet(x, Math::max)¨ pour la plus longue attente (Q1).

3. Avec ¨LongAdder¨, ¨MetricsRaceTest¨ et ¨BoardingRaceTest¨ passent. En remplaçant temporairement ¨delivered¨ par un ¨long¨, ¨MetricsRaceTest¨ échoue : ¨expected: <800000> but was: <708095>¨ (valeur différente à chaque exécution, selon l'ordonnancement des threads). Avec ¨LongAdder¨ remis, le test repasse.
4. Model - les données de la ville: 1. `CityMap.neighbors(id)` renvoie `neighbors[id]`, une case d'un tableau `int[][]` qui contient les identifiants des voisins. Le tableau est construit par `buildAdjacency` en deux passes sur les tronçons. La première compte le degré de chaque nœud, ce qui permet de créer chaque tableau à la taille exacte. La seconde remplit les tableaux, dans les deux sens puisque les tronçons sont non orientés, à l'aide du compteur `fill[]`. Une `List<List<Integer>>` stockerait des objets `Integer` et des listes redimensionnables : plus de mémoire, plus d'indirections, et une structure modifiable alors que le réseau ne change jamais.

2. Sans setter et avec `List.copyOf`, les nœuds, les tronçons et les lignes ne peuvent plus changer après la construction, même si l'appelant modifie ses propres listes. Plusieurs threads peuvent donc les lire sans synchronisation. Le paquetage `ui` en profite sur le thread de l'interface (EDT), pendant que le moteur lit la même carte sur ses threads. Limite : `neighbors(id)` renvoie le tableau interne, que l'appelant ne doit pas modifier. C'est une convention, pas une garantie du langage.

3. Un arrêt est une intersection où au moins une ligne s'arrête (`isStop`). Un arrêt de correspondance est desservi par au moins deux lignes (`isTransferStop`). Un terminus est le premier ou le dernier nœud d'une ligne ; ils sont donnés par `terminals()`.

4. Dans le scénario par défaut, la ville compte 811 nœuds et le nœud 0, une intersection, a un degré de 5.

Settings - les réglages: 1. Les valeurs par défaut sont dans `src/main/resources/simulation.properties`. Quand on choisit `gros-bus`, `ScenarioChooser.choose` appelle `Scenarios.load("gros-bus")`, puis `Resources.open` ouvre `/scenarios/gros-bus.properties`. `Settings.withOverrides` lit d'abord les valeurs par défaut, puis les clés du scénario les remplacent. `Settings.from` convertit et vérifie les valeurs, presque toutes avec `Keys`. Enfin, `ScenarioChooser` renvoie à `Main` un `Choice` qui contient le nom et les réglages.

2. `getResourceAsStream` lit les fichiers sur le classpath, avec le code compilé. La lecture ne dépend donc pas du dossier de travail et fonctionne aussi depuis un JAR. Avec le bouton Play, IntelliJ copie `src/main/resources` dans le classpath : les scénarios sont trouvés sans configurer de chemin.

3. Avec `fleet.busCapacity = 0`, le scénario est refusé avec le message `fleet.busCapacity = 0 : hors plage [1 .. 100]`. C'est `Keys` (méthode `check`, appelée par `integer`) qui lance une `IllegalArgumentException`, et `ScenarioChooser` l'affiche dans la fenêtre « Scénario invalide ». C'est mieux qu'un plantage plus tard : l'erreur arrive avant le démarrage et nomme la clé fautive.

Graph - Dijkstra générique: 1. La `PriorityQueue` donne toujours l'entrée la moins chère à explorer. Chaque `Entry` contient un nœud et le coût cumulé depuis les sources au moment de l'ajout.

2. Quand on trouve un chemin moins cher vers un nœud déjà dans la file, on ajoute une nouvelle entrée et l'ancienne reste. À sa sortie, son coût dépasse `cost.get(node)` et elle est ignorée. La retirer tout de suite coûterait O(n) avec la `PriorityQueue` de Java.

3. La version actuelle contient deux utilisations. Dans `BusLinePlanner.drawCandidate`, un nœud est l'indice d'une intersection et un pas coûte la longueur de la route × (1 + 3 × le nombre de lignes qui l'empruntent déjà). Dans `TripPlanner.calculateBusRoute`, un nœud est un `Boarding` (arrêt, ligne) et un pas coûte les minutes de trajet et d'arrêt, ou les minutes de correspondance. La troisième était `Roads.fastestRoute` pour les Uber (nœud du réseau routier, une minute par tronçon) ; elle utilise maintenant un parcours en largeur depuis la question Q14.

4. Avec V nœuds et E pas, `find` est en O((V + E) log E) en temps, car chaque entrée ajoutée ou retirée de la file coûte O(log E). La mémoire est en O(V + E).

Signé: Jonathan Sainthelmy

Tests unitaires:

Test de Jonathan (paquetage settings, SettingsTest.aValueThatIsNotANumberIsRefusedWithTheKeyName)
- Comportement vérifié : une valeur non numérique est refusée avec un message qui nomme la clé.
- Cas limite couvert : du texte (abc) là où un entier est attendu.

Pourquoi enregistrer sur un clic plutôt qu'à chaque tick ?

Écrire dans une base de données est lent, car cela sollicite le disque. À chaque tick, la simulation serait ralentie uniquement pour sauvegarder. Par ailleurs, comparer des scénarios ne demande qu'une ligne par séance : il est inutile de stocker des milliers de lignes quasi identiques. Le clic convient bien : il est rare, volontaire, et les quelques millisecondes d'écriture passent inaperçues.

Pourquoi un PreparedStatement plutôt qu'un + ?

Lorsqu'on insère une valeur dans le SQL avec un +, elle devient une partie de la requête. Avec un nom comme L'Heure, on obtient VALUES ('L'Heure') : l'apostrophe referme la chaîne trop tôt et provoque une erreur de syntaxe. Si une personne glisse volontairement du SQL dans la valeur ('); DROP TABLE run_stats; --), il sera réellement exécuté : c'est l'injection SQL.

Avec un PreparedStatement, la requête est d'abord envoyée avec ses ?, puis les valeurs arrivent comme de simples données, jamais comme du code. Les apostrophes et les guillemets n'ont alors plus aucun effet sur la requête.

signé Arris Haddad

Nombre d'arrêts par ligne

La requête utilise une jointure entre bus_line_nodes et nodes pour associer les lignes aux intersections.

COUNT(*) compte les arrêts, GROUP BY regroupe les résultats par ligne et ORDER BY classe les lignes selon leur nombre d'arrêts.
Ligne la plus longue

La requête compte le nombre de nœuds associés à chaque ligne avec COUNT(*).
ORDER BY nodes DESC classe les lignes de la plus longue à la plus courte et LIMIT 1 retourne uniquement la plus longue.

ORDER BY nodes DESC classe les lignes de la plus longue à la plus courte et LIMIT 1 retourne uniquement la plus longue.
signé Arris Haddad
La génération en damier utilise un tableau à deux dimensions int[rows][columns] pour conserver les identifiants des intersections.

La conversion des coordonnées vers l'identifiant se fait avec grid[row][column].

Pour retrouver les coordonnées à partir d'un identifiant :
- row = id / columns
- column = id % columns
  Chaque intersection est reliée à son voisin de droite et à son voisin du dessous.

Le nombre total de routes avant tout retrait est :
\[
r(c-1)+c(r-1)
\]

où r représente le nombre de rangées et c le nombre de colonnes.

Un léger décalage aléatoire (jitter) est ajouté aux intersections pour éviter une grille parfaitement artificielle.

Le paramètre city.roadLayout permet de choisir entre deux modes :
- organique : génération aléatoire des intersections.
- damier : génération régulière en grille.
- signé Arris Haddad

 




