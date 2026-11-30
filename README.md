# Fashion Hacker

Suggests an outfit for the day based on weather information and clothes in closet.

## The Problem

I have to spend a few minutes every morning trying to decide what outfit to wear based on the weather.
I wish I could have it automated for me so I can just get it and get out the door.

## How It Works

Fashion Hacker is a Java command-line tool that recommends outfits based on current weather or upcoming forecasts and the clothes in a personal closet. You can view, add, and remove closet items, then request an outfit suggestion. To make a recommendation, the application reads the saved closet, retrieves temperature and precipitation from the National Weather Service API using Java's `HttpClient`, parses the response with Jackson, and selects suitable clothes. Closet data is stored in a local JSON file so it persists between runs.

![System diagram](docs/diagram.svg) ([editable source](docs/diagram.json))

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
mvn compile exec:java -Dexec.mainClass=com.fashionhacker.FashionHackerApp
```

Follow the menu prompts to manage your closet or request an outfit for the current weather, an upcoming multi-hour window, or a future forecast period. Recommendations require US latitude and longitude coordinates. Closet data is saved to `data/closet.json` by default; set `FASHION_HACKER_CLOSET` to use a different file.

## Example
```
$ mvn -q compile exec:java -Dexec.mainClass=com.fashionhacker.FashionHackerApp

Fashion Hacker
1. View closet
2. Add clothing
3. Remove clothing
4. Get outfit recommendation
0. Exit
Choose an option: 2
Clothing name: Flannel Shirt
Categories: TOP, BOTTOM, FOOTWEAR, OUTERWEAR
Category: TOP
Comfortable minimum temperature (F): 40
Comfortable maximum temperature (F): 70
Suitable for rainy weather? (y/n): n
Added Flannel Shirt to your closet.

... (after adding Jeans [BOTTOM, 35-75 F, n], Waterproof Boots [FOOTWEAR, 30-70 F, y], and Rain Jacket [OUTERWEAR, 35-65 F, y]) ...

Choose an option (1-4, m for menu, 0 to exit): 4
Recommendation mode:
1. Current weather
2. Upcoming hours forecast
3. Future forecast period
Choose a recommendation mode: 1
Latitude (-90 to 90): 47.6062
Longitude (-180 to 180): -122.3321

Weather: Light Rain Likely, 48 F, precipitation chance: 67%
Recommended outfit:
1. Flannel Shirt - TOP, 40-70 F, rain suitable: no
2. Jeans - BOTTOM, 35-75 F, rain suitable: no
3. Waterproof Boots - FOOTWEAR, 30-70 F, rain suitable: yes
4. Rain Jacket - OUTERWEAR, 35-65 F, rain suitable: yes

Choose an option (1-4, m for menu, 0 to exit): 0
```

## Demo

[Youtube](https://youtu.be/D_-SZMaqetQ)

## Roadmap

- [ ] Color matching 
- [ ] Multiple saved locations/default location
- [ ] Outfit history
- [x] Forecast-based recommendations (for the future)


## Author

Chase Dawson-Kolb ([Github](https://www.github.com/Chasay1))