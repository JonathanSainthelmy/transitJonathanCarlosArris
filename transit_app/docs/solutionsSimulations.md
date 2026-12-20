1- sans-uber: Les chauffeurs d'uber et les clients hors réseau. Il ne s'agit pas d'une bonne nouvelle pour tout le monde,car les clients hors réseau perdent quand même leur moyen de transport

2- Ville-dense: La réduction de city.intersectionSpacing de 150 à 100 pixels permet de placer davantage d'intersections dans la même superficie, donc il y a plus de noeuds dans la simulation. Par défaut, on a généré 811 noeuds, puis il y a eu 1178 noeuds dans la simulation de la "ville-dense". Selon les résultats du tableau en dessous, la plus grande différence noté est le nombre de clients en attente qui est plus élevé en ¨ville-dense¨ (default: 30, ville-dense: 44). Ce changement peut conclure que, comme la ville détient plus de noeuds et plus petit en taille, il y a plus de clients présents en attente que l'autre simulation.

3- Stress-test: Le moteur, après un certain, commence à avoir des petits arrêts ou ralentissement, le plus longtemps que je laisse roullé le système. La partie du code qui est en train de ralentir la lecture du transit doit se trouver dans la classe Uber, plus spécifiquement la méthode claimNearestRequest, parce que c'est là que chaque Uber tri les demandes disponibles de transporter les clients, et, plus la file d'attente s'agrandit, plus le moteur commence à prendre plus de volume de mémoire et temps pour gérer les clients.

| Scénario | Heure simulée | En attente (bus / Uber) | Bus FULL | Attente moyenne | Trajet porte-à-porte | Prix moyen d'un trajet | Rythme du moteur en ×16 |
|----------|---------------|-------------------------|----------|-----------------|----------------------|------------------------|-------------------------|
| defaut   | 16:25 | 30 | 1 | 27.1 min | 91.7 min | 5,72$ | 320 ticks/s |
| ville-dense | 16:25 | 44 | 0 | 27.3 min | 91.1 min | 5,50$ | 320 ticks/s |
| stress-test | 16:25 | 1005 | 0 | 12.8 min | 81.6 min | 5,34$ | 320 ticks/s |


Les limites du modèle du transit:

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

Signé: Carlos Herrera-Goya




 




