param([string]$Data="$PSScriptRoot/coverage.json")
$movies="Dune (2021)|Dune Part Two|Inside Out 2|Moana 2|Wicked|Oppenheimer|Barbie|The Wild Robot|Flow|Anora|Gladiator II|Twisters|Conclave|The Substance|Sinners|Superman (2025)|F1 (2025)|A Minecraft Movie|Elio|Zootopia 2|Alien|Aliens|Psycho|The Shining|Jaws|Get Out|Us|Nope|Hereditary|The Conjuring|It (2017)|The Ring (2002)|Halloween (1978)|A Quiet Place|The Exorcist|Toy Story|Finding Nemo|Cars|Coco|Up|Ratatouille|WALL-E|Frozen|Encanto|Brave|Shrek|Paddington|Paddington 2|The Lion King (1994)|The Lion King (2019)|The Incredibles|Soul|Luca|Aladdin (1992)|Mulan (1998)|Skyfall|Casino Royale (2006)|Die Hard|Speed|John Wick|The Matrix|Terminator 2|Mad Max Fury Road|The Dark Knight|Iron Man|Black Panther|Avengers Endgame|Top Gun Maverick|Mission Impossible|Inception|Interstellar|Tenet|Avatar|Titanic|Casablanca|Citizen Kane|The Godfather|The Godfather Part II|Rocky|The Wizard of Oz|Vertigo|Rear Window|Back to the Future|Jurassic Park|Forrest Gump|Goodfellas|The Truman Show|Arrival|Parasite|Spirited Away|The Blue Elephant|The Yacoubian Building|Cairo Station|The Mummy (1969)|The Message (1976)|Wadjda|Capernaum|Theeb|The Insult|The Salesman" -split '\|'
$items=@($movies)
foreach($s in 'Lost','Friends','Stranger Things','Bluey','Mawara Al Tabiaa','Breaking Bad'){1..2|ForEach-Object{$items+="$s S01E0$_"}}
$db=if(Test-Path $Data){Get-Content $Data -Raw|ConvertFrom-Json -AsHashtable}else{@{}}
foreach($name in $items){
$r=$db[$name]
[pscustomobject]@{Title=$name;Episode=$name -match 'S01E';Matched=$null -ne $r;Warning=[bool]$r.warning;Start=$null -ne $r.start;Complete=($null -ne $r.start -and $r.end -gt $r.start);Category=$r.category;Edition=$r.edition;LatencyMs=$r.latency;Calls=0}
}
