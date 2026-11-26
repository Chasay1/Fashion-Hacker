# Fashion Hacker

Suggests an outfit for the day based on weather information and clothes in closet.

## The Problem

I have to spend a few minutes every morning trying to decide what outfit to wear based on the weather.
I wish I could have it automated for me so I can just get it and get out the door.

## How It Works

Fashion Hacker will be a Java command-line tool that recommends outfits based on current weather and the clothes in a personal closet. The MVP will let users view, add, and remove closet items, then request an outfit suggestion. To make a recommendation, the application will read the saved closet, retrieve temperature and precipitation from the National Weather Service API using Java's `HttpClient`, parse the response with Jackson, and select suitable clothes. Closet data will be stored in a local JSON file so it can persist between runs.

![Planned system diagram](diagram.png) ([editable source](diagram.json))

## Tech Stack

- **Language:** Java
- **Libraries:** Java `HttpClient`, Jackson
- **External tools:** National Weather Service API
- **Data storage:** Local JSON file

## Setup

Requires JDK 17 or newer and Maven.

```bash
git clone https://github.com/Chasay1/Fashion-Hacker
cd Fashion-Hacker
mvn test
```

## Usage

```bash
mvn exec:java -Dexec.mainClass=com.fashionhacker.FashionHackerApp
```

Follow the menu prompts to manage your closet or request an outfit. Recommendations require latitude and longitude coordinates. Closet data is saved to `data/closet.json` by default; set `FASHION_HACKER_CLOSET` to use a different file.

## Roadmap

- [ ] Color matching 
- [ ] Multiple saved locations/default location
- [ ] Outfit history
- [ ] Forecast-based recommendations (for the future)


## Author

Chase Dawson-Kolb ([Github](https://www.github.com/Chasay1))