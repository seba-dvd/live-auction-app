# Abstract {-}

This report presents the design of **Live Auction App**, a real-time auction web platform that uses virtual coins, developed for the course Software Project for Telecommunications. Users register, receive 1000 coins, create auctions and bid, and everyone following an auction sees new bids and the countdown instantly. Funds are reserved when a user bids and released when someone outbids them, a bid in the last 30 seconds extends the auction, and when the auction ends the winner is charged and the seller is credited automatically.

The architecture has two Spring Boot microservices behind an API gateway: user-service (accounts, authentication, wallet) and auction-service (auctions, bids, WebSocket notifications), which communicate over REST. Data is stored in MySQL, with one schema per service, and accounts use the Spring Security `users` and `authorities` tables. Concurrent bids stay correct thanks to a pessimistic lock on the auction. The application runs in Docker containers, with Docker Compose and continuous integration.

The team of five students follows Scrum. The report describes the methodology, the roles, the architecture, the use case and class diagrams and the database structure.
