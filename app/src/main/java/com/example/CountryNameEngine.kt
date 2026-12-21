package com.example

import kotlin.random.Random

data class CountryInfo(
  val dialCode: String,
  val countryName: String,
  val flagEmoji: String,
  val regionGroup: String = "Global"
)

object CountryNameEngine {

  // Bangladesh (South Asian Bengali)
  private val bangladeshFirstNames = listOf(
    "Tanvir", "Rahim", "Karim", "Sakib", "Mehedi", "Arif", "Hasan", "Naim", "Fahim", "Sabbir",
    "Ashik", "Rifat", "Shakil", "Mahmud", "Alamin", "Zubair", "Imran", "Tarek", "Sojib", "Nahid",
    "Nusrat", "Sadia", "Mitu", "Mim", "Tania", "Sharmin", "Farhana", "Jannat", "Ayesha", "Sumaiya",
    "Rashed", "Arman", "Monir", "Ripon", "Anik", "Shimul", "Rony", "Biplob", "Jahid", "Kamrul",
    "Shuvo", "Shafiq", "Tamim", "Touhid", "Sourav", "Kazi", "Mostafa", "Siddik", "Nazmul", "Babul",
    "Rubel", "Milon", "Rasel", "Mamun", "Sujan", "Limon", "Habib", "Shohag", "Selim", "Kabir"
  )
  private val bangladeshLastNames = listOf(
    "Hossain", "Ahmed", "Islam", "Rahman", "Khan", "Chowdhury", "Hasan", "Ali", "Sarker", "Uddin",
    "Miah", "Molla", "Bhuiyan", "Akter", "Khatun", "Begum", "Talukder", "Sikder", "Howlader", "Sheikh",
    "Majumder", "Dewan", "Bepari", "Munshi", "Patwary", "Mondal", "Biswas", "Ghosh", "Roy", "Das"
  )

  // India
  private val indiaFirstNames = listOf(
    "Rahul", "Amit", "Rohit", "Vikas", "Suresh", "Deepak", "Ajay", "Vijay", "Manoj", "Sanjay",
    "Anil", "Sunil", "Rajesh", "Pooja", "Priya", "Anjali", "Sneha", "Kavita", "Ritu", "Neha",
    "Aarav", "Vihaan", "Aditya", "Rohan", "Kabir", "Ananya", "Diya", "Isha", "Riya", "Kiran",
    "Arjun", "Karthik", "Ramesh", "Ganesh", "Manish", "Sachin", "Gaurav", "Naveen", "Abhishek", "Harsh",
    "Shreya", "Simran", "Megha", "Swati", "Rashmi", "Deepika", "Shalini", "Sonam", "Komal", "Divya"
  )
  private val indiaLastNames = listOf(
    "Sharma", "Verma", "Patel", "Singh", "Kumar", "Gupta", "Yadav", "Das", "Joshi", "Mishra",
    "Reddy", "Nair", "Iyer", "Chauhan", "Mehta", "Shah", "Malhotra", "Bhatia", "Saxena", "Mukherjee",
    "Banerjee", "Chatterjee", "Pillai", "Menon", "Rao", "Kulkarni", "Deshmukh", "Choudhury", "Bose", "Sen"
  )

  // Pakistan & Afghanistan
  private val pakistanFirstNames = listOf(
    "Muhammad", "Ali", "Hamza", "Usman", "Bilal", "Zubair", "Omer", "Hassan", "Ahmed", "Tariq",
    "Farhan", "Babar", "Shahid", "Waqas", "Kashif", "Fatima", "Ayesha", "Zainab", "Maryam", "Sana",
    "Hira", "Mahnoor", "Sadia", "Nimra", "Iqra", "Shaheen", "Haris", "Noman", "Junaid", "Danish",
    "Asad", "Rehan", "Kamran", "Faisal", "Adnan", "Sohail", "Rizwan", "Imtiaz", "Naveed", "Shoaib"
  )
  private val pakistanLastNames = listOf(
    "Khan", "Malik", "Ahmed", "Chaudhry", "Qureshi", "Bhatti", "Shah", "Abbasi", "Raza", "Siddiqui",
    "Mirza", "Gondal", "Jutt", "Butt", "Cheema", "Warraich", "Bajwa", "Rehman", "Ansari", "Dar",
    "Mughal", "Tareen", "Niazi", "Durrani", "Yousafzai", "Afridi", "Khattak", "Gilani", "Gardezi", "Laghari"
  )

  // Arab World (Saudi, UAE, Qatar, Kuwait, Egypt, Levant, North Africa)
  private val arabFirstNames = listOf(
    "Abdullah", "Mohammed", "Omar", "Fahad", "Khalid", "Saud", "Sultan", "Abdulaziz", "Yousef", "Ibrahim",
    "Tariq", "Zaid", "Nasser", "Mansoor", "Faisal", "Noura", "Sara", "Reem", "Hessa", "Maha",
    "Fatima", "Layan", "Dana", "Joud", "Salma", "Huda", "Amira", "Zahra", "Mariam", "Aisha",
    "Hamad", "Majid", "Walid", "Bader", "Salem", "Turki", "Rashed", "Ziyad", "Bandar", "Mishal",
    "Rawan", "Shahad", "Ghadah", "Lina", "Yasmin", "Layla", "Hana", "Dina", "Basma", "Rania"
  )
  private val arabLastNames = listOf(
    "Al-Otaibi", "Al-Ghamdi", "Al-Shehri", "Al-Zahrani", "Al-Harbi", "Al-Dosari", "Al-Mutairi", "Al-Qahtani",
    "Al-Enazi", "Al-Shammari", "Al-Rashidi", "Al-Bishi", "Al-Subaie", "Al-Khalidi", "Al-Malki", "Al-Amri",
    "Al-Shahrani", "Al-Hajri", "Al-Marri", "Al-Suwaidi", "Al-Nuaimi", "El-Sayed", "El-Masry", "Mansour", "Hassan", "Mahmoud"
  )

  // Indonesia
  private val indonesiaFirstNames = listOf(
    "Budi", "Agus", "Bambang", "Hadi", "Eko", "Joko", "Rizky", "Aditya", "Bayu", "Dimas",
    "Fajar", "Gilang", "Hendra", "Indra", "Kurniawan", "Siti", "Nur", "Dewi", "Putri", "Tri",
    "Sri", "Ratna", "Wulan", "Anggraini", "Lestari", "Mega", "Rina", "Dian", "Ayu", "Novi",
    "Wahyu", "Bagus", "Anom", "Rudi", "Teguh", "Sigit", "Danang", "Ilham", "Surya", "Firman"
  )
  private val indonesiaLastNames = listOf(
    "Pratama", "Saputra", "Wijaya", "Setiawan", "Hidayat", "Kusuma", "Santoso", "Purnomo", "Wibowo",
    "Siregar", "Nasution", "Lubis", "Simanjuntak", "Hutapea", "Gunawan", "Susanto", "Hartono", "Tan",
    "Kusumo", "Sudrajat", "Suryono", "Handoko", "Prasetyo", "Nugroho", "Suharto", "Yudhoyono"
  )

  // Malaysia & Singapore & Brunei
  private val malaysiaFirstNames = listOf(
    "Ahmad", "Mohd", "Muhammad", "Amir", "Danial", "Farhan", "Hafiz", "Izzat", "Khairul", "Luqman",
    "Nabil", "Razak", "Syamil", "Taufiq", "Zul", "Nur", "Aina", "Farah", "Iffah", "Nadia",
    "Siti", "Syakirah", "Wardah", "Yasmin", "Zulaikha", "Chong", "Tan", "Lee", "Muthu", "Ravi",
    "Hakim", "Zaim", "Faizal", "Azlan", "Harith", "Syakir", "Iskandar", "Alif", "Aqil", "Khairi"
  )
  private val malaysiaLastNames = listOf(
    "Abdullah", "Ibrahim", "Ismail", "Othman", "Rahman", "Salleh", "Yusof", "Zainal", "Hassan",
    "Mansor", "Cheong", "Khoo", "Lim", "Subramaniam", "Murugan", "Pillai", "Gomez", "Pereira",
    "Kamaruddin", "Baharuddin", "Jaafar", "Mahmud", "Mustafa", "Sulaiman", "Bakar", "Ariffin"
  )

  // Philippines
  private val philippinesFirstNames = listOf(
    "Angelo", "Christian", "Daniel", "Gabriel", "Joshua", "Mark", "Nathaniel", "Paul", "John", "Rafael",
    "Althea", "Angel", "Bea", "Chloe", "Danielle", "Hannah", "Jasmine", "Kaye", "Nicole", "Princess",
    "Miguel", "Paolo", "Alden", "Dingdong", "Jericho", "Gerald", "Enrique", "Inigo", "Matteo", "Kiko"
  )
  private val philippinesLastNames = listOf(
    "Santos", "Reyes", "Cruz", "Bautista", "Ocampo", "Garcia", "Mendoza", "Torres", "Tomas", "Andrada",
    "Castillo", "Flores", "Villanueva", "Ramos", "Castro", "Rivera", "Aquino", "Dela Cruz", "Morales",
    "Navarro", "Delos Reyes", "Salazar", "Mercado", "Soriano", "Pascual", "Valdez", "Padilla"
  )

  // Vietnam
  private val vietnamFirstNames = listOf(
    "Anh", "Bao", "Chau", "Duc", "Duy", "Hai", "Hieu", "Hoang", "Huy", "Khang",
    "Khoi", "Long", "Minh", "Nam", "Phong", "Phuc", "Quan", "Quang", "Son", "Thang",
    "Ha", "Hanh", "Hoa", "Lan", "Linh", "Mai", "Ngoc", "Nhi", "Phuong", "Trang"
  )
  private val vietnamLastNames = listOf(
    "Nguyen", "Tran", "Le", "Pham", "Hoang", "Huynh", "Phan", "Vu", "Vo", "Dang",
    "Bui", "Do", "Ho", "Ngo", "Duong", "Ly", "Dinh", "Dao", "Doan", "Luu"
  )

  // Thailand
  private val thailandFirstNames = listOf(
    "Somchai", "Somsak", "Arthit", "Kittisak", "Narong", "Prawit", "Chaiwat", "Kittipong", "Anan", "Thanakorn",
    "Kanya", "Malee", "Supaporn", "Sunisa", "Rattana", "Siriporn", "Patcharee", "Wannipa", "Nantana", "Duangjai"
  )
  private val thailandLastNames = listOf(
    "Saetang", "Saelim", "Prasert", "Wongsuwan", "Rattanakorn", "Suksom", "Phonphiboon", "Chaiprasert", "Thongdi", "Kittisuk"
  )

  // East Asia (China, Hong Kong, Taiwan)
  private val eastAsiaFirstNames = listOf(
    "Wei", "Jian", "Hao", "Lei", "Tao", "Yang", "Jun", "Bo", "Xin", "Feng",
    "Ming", "Chao", "Zhen", "Lin", "Peng", "Yan", "Fang", "Li", "Na", "Min",
    "Ting", "Jie", "Ying", "Hui", "Dan", "Lan", "Qian", "Ping", "Xia", "Rui"
  )
  private val eastAsiaLastNames = listOf(
    "Wang", "Li", "Zhang", "Liu", "Chen", "Yang", "Huang", "Zhao", "Wu", "Zhou",
    "Xu", "Sun", "Ma", "Zhu", "Hu", "Guo", "He", "Gao", "Lin", "Luo"
  )

  // Japan
  private val japanFirstNames = listOf(
    "Haruto", "Yuto", "Sota", "Riku", "Haruki", "Ryusei", "Kaito", "Taiga", "Ren", "Hinata",
    "Yui", "Hina", "Aoi", "Rin", "Mio", "Sakura", "Koharu", "Akari", "Mei", "Ema"
  )
  private val japanLastNames = listOf(
    "Sato", "Suzuki", "Takahashi", "Tanaka", "Watanabe", "Ito", "Nakamura", "Kobayashi", "Yamamoto", "Kato",
    "Yoshida", "Yamada", "Sasaki", "Yamaguchi", "Saito", "Matsumoto", "Inoue", "Kimura", "Hayashi", "Shimizu"
  )

  // South Korea
  private val koreaFirstNames = listOf(
    "Min-jun", "Seo-jun", "Do-yun", "Ye-jun", "Si-woo", "Ha-joon", "Ji-ho", "Ju-won", "Ji-hu", "Jun-seo",
    "Seo-yeon", "Seo-yun", "Ji-woo", "Seo-hyeon", "Min-seo", "Ha-eun", "Ha-yun", "Yun-seo", "Ji-min", "Chae-won"
  )
  private val koreaLastNames = listOf(
    "Kim", "Lee", "Park", "Choi", "Jung", "Kang", "Cho", "Yoon", "Jang", "Lim",
    "Han", "Oh", "Seo", "Shin", "Kwon", "Hwang", "Ahn", "Song", "Ryu", "Hong"
  )

  // USA & Canada & Anglo
  private val usaFirstNames = listOf(
    "James", "John", "Robert", "Michael", "David", "William", "Richard", "Joseph", "Thomas", "Charles",
    "Daniel", "Matthew", "Anthony", "Mark", "Donald", "Steven", "Paul", "Andrew", "Joshua", "Kevin",
    "Mary", "Patricia", "Jennifer", "Linda", "Elizabeth", "Barbara", "Susan", "Jessica", "Sarah", "Karen",
    "Nancy", "Lisa", "Betty", "Margaret", "Sandra", "Ashley", "Kimberly", "Emily", "Donna", "Michelle",
    "Ethan", "Liam", "Mason", "Oliver", "Lucas", "Noah", "Aiden", "Jackson", "Logan", "Alexander"
  )
  private val usaLastNames = listOf(
    "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia", "Miller", "Davis", "Rodriguez", "Martinez",
    "Hernandez", "Lopez", "Gonzalez", "Wilson", "Anderson", "Thomas", "Taylor", "Moore", "Jackson", "Martin",
    "Lee", "Perez", "Thompson", "White", "Harris", "Sanchez", "Clark", "Ramirez", "Lewis", "Robinson",
    "Walker", "Young", "Allen", "King", "Wright", "Scott", "Torres", "Nguyen", "Hill", "Flores"
  )

  // UK & Ireland & Australia & New Zealand
  private val ukFirstNames = listOf(
    "Oliver", "George", "Harry", "Jack", "Jacob", "Noah", "Charlie", "Muhammad", "Thomas", "Oscar",
    "William", "James", "Henry", "Leo", "Alfie", "Alexander", "Logan", "Arthur", "Amelia", "Olivia",
    "Isla", "Emily", "Ava", "Ella", "Mia", "Jessica", "Charlotte", "Poppy", "Sophie", "Grace",
    "Callum", "Connor", "Finlay", "Liam", "Rory", "Euan", "Brodie", "Fraser", "Hamish", "Angus"
  )
  private val ukLastNames = listOf(
    "Smith", "Jones", "Taylor", "Brown", "Williams", "Wilson", "Johnson", "Davies", "Robinson", "Wright",
    "Thompson", "Evans", "Walker", "White", "Roberts", "Green", "Hall", "Wood", "Jackson", "Clarke",
    "Murphy", "Kelly", "O'Sullivan", "Walsh", "Smith", "O'Brien", "Byrne", "Ryan", "O'Connor", "O'Neill"
  )

  // Hispanic & Latin America (Mexico, Spain, Colombia, Argentina, Peru, Chile, etc.)
  private val hispanicFirstNames = listOf(
    "Mateo", "Santiago", "Sebastian", "Leonardo", "Matias", "Emiliano", "Diego", "Daniel", "Lucas", "Alejandro",
    "Sofia", "Valentina", "Isabella", "Camila", "Valeria", "Mariana", "Gabriela", "Daniela", "Victoria", "Lucia",
    "Carlos", "Jose", "Manuel", "Javier", "Fernando", "Jorge", "Ricardo", "Eduardo", "Raul", "Andres",
    "Carmen", "Elena", "Paula", "Rosa", "Teresa", "Laura", "Patricia", "Monika", "Claudia", "Beatriz"
  )
  private val hispanicLastNames = listOf(
    "Hernandez", "Garcia", "Martinez", "Lopez", "Gonzalez", "Rodriguez", "Perez", "Sanchez", "Ramirez", "Cruz",
    "Flores", "Gomez", "Morales", "Vazquez", "Jimenez", "Reyes", "Diaz", "Torres", "Gutierrez", "Ruiz",
    "Alvarez", "Castillo", "Romero", "Moreno", "Herrera", "Medina", "Aguilar", "Vargas", "Guzman", "Castro"
  )

  // Brazil & Portugal
  private val brazilFirstNames = listOf(
    "Miguel", "Arthur", "Heitor", "Bernardo", "Davi", "Lorenzo", "Thales", "Gabriel", "Pedro", "Lucas",
    "Alice", "Sophia", "Helena", "Valentina", "Laura", "Isabella", "Manuela", "Julia", "Heloisa", "Luiza",
    "Matheus", "Gustavo", "Felipe", "Thiago", "Vinicius", "Rodrigo", "Leonardo", "Eduardo", "Bruno", "Caio"
  )
  private val brazilLastNames = listOf(
    "Silva", "Santos", "Oliveira", "Souza", "Rodrigues", "Ferreira", "Alves", "Pereira", "Lima", "Gomes",
    "Costa", "Ribeiro", "Martins", "Carvalho", "Almeida", "Lopes", "Soares", "Fernandes", "Vieira", "Barbosa",
    "Rocha", "Dias", "Nascimento", "Andrade", "Moreira", "Nunes", "Marques", "Machado", "Mendes", "Freitas"
  )

  // France & Belgium
  private val franceFirstNames = listOf(
    "Gabriel", "Leo", "Raphael", "Arthur", "Louis", "Lucas", "Adam", "Jules", "Hugo", "Mael",
    "Emma", "Jade", "Louise", "Alice", "Chloe", "Lina", "Lea", "Rose", "Anna", "Mila",
    "Maxime", "Antoine", "Thomas", "Alexandre", "Nicolas", "Julien", "Romain", "Pierre", "Paul", "Vincent"
  )
  private val franceLastNames = listOf(
    "Martin", "Bernard", "Thomas", "Petit", "Robert", "Richard", "Durand", "Dubois", "Moreau", "Laurent",
    "Simon", "Michel", "Lefebvre", "Leroy", "Roux", "David", "Bertrand", "Morel", "Fournier", "Girard",
    "Bonnet", "Dupont", "Lambert", "Fontaine", "Rousseau", "Vincent", "Muller", "Lefevre", "Faure", "Andre"
  )

  // Germany, Austria, Switzerland
  private val germanyFirstNames = listOf(
    "Noah", "Matteo", "Leon", "Finn", "Paul", "Elias", "Emil", "Luka", "Louis", "Henry",
    "Mia", "Emma", "Sofia", "Hannah", "Emilia", "Lina", "Mila", "Ella", "Klara", "Lea",
    "Maximilian", "Alexander", "Felix", "Jonas", "Lukas", "Niklas", "Tim", "Jan", "Philipp", "Moritz"
  )
  private val germanyLastNames = listOf(
    "Mueller", "Schmidt", "Schneider", "Fischer", "Weber", "Meyer", "Wagner", "Becker", "Schulz", "Hoffmann",
    "Schaefer", "Koch", "Bauer", "Richter", "Klein", "Wolf", "Schroeder", "Neumann", "Schwarz", "Zimmermann",
    "Braun", "Krueger", "Hofmann", "Hartmann", "Lange", "Schmitt", "Werner", "Schmitz", "Krause", "Meier"
  )

  // Italy
  private val italyFirstNames = listOf(
    "Leonardo", "Francesco", "Alessandro", "Lorenzo", "Mattia", "Andrea", "Gabriele", "Riccardo", "Tommaso", "Edoardo",
    "Sofia", "Giulia", "Aurora", "Ginevra", "Alice", "Beatrice", "Emma", "Giorgia", "Vittoria", "Matilde"
  )
  private val italyLastNames = listOf(
    "Rossi", "Russo", "Ferrari", "Esposito", "Bianchi", "Romano", "Colombo", "Ricci", "Marino", "Greco",
    "Bruno", "Gallo", "Conti", "De Luca", "Mancini", "Costa", "Giordano", "Rizzo", "Lombardi", "Moretti"
  )

  // Russia & Eastern Europe & Central Asia
  private val russiaFirstNames = listOf(
    "Alexander", "Mikhail", "Maxim", "Artem", "Ivan", "Dmitry", "Daniil", "Kirill", "Andrey", "Egor",
    "Sofia", "Anna", "Maria", "Victoria", "Alisa", "Polina", "Eva", "Alexandra", "Anastasia", "Daria",
    "Nikita", "Ilya", "Timofey", "Matvey", "Roman", "Vladimir", "Yaroslav", "Fedor", "Gleb", "Konstantin"
  )
  private val russiaLastNames = listOf(
    "Ivanov", "Smirnov", "Kuznetsov", "Popov", "Vasiliev", "Petrov", "Sokolov", "Mikhailov", "Fedorov", "Morozov",
    "Volkov", "Alekseev", "Lebedev", "Semenov", "Egorov", "Pavlov", "Kozlov", "Stepanov", "Nikolaev", "Orlov",
    "Andreev", "Makarov", "Nikitin", "Zakharov", "Zaytsev", "Soloviev", "Borisov", "Yakovlev", "Vorobiev", "Frolov"
  )

  // Turkey & Azerbaijan
  private val turkeyFirstNames = listOf(
    "Yusuf", "Alparslan", "Goktug", "Omer", "Kerem", "Mustafa", "Ali", "Ahmet", "Mehmet", "Baris",
    "Zeynep", "Defne", "Asel", "Elif", "Zumra", "Azra", "Nehir", "Eylul", "Ecrin", "Meryem",
    "Emir", "Yagiz", "Ege", "Kaan", "Burak", "Can", "Mert", "Emre", "Arda", "Tolga"
  )
  private val turkeyLastNames = listOf(
    "Yilmaz", "Kaya", "Demir", "Celik", "Sahin", "Yildiz", "Yildirim", "Ozturk", "Aydin", "Ozdemir",
    "Arslan", "Dogan", "Kilic", "Aslan", "Cetin", "Kara", "Koc", "Kurt", "Ozkan", "Simsek",
    "Polat", "Erdogan", "Yavuz", "Coskun", "Acar", "Aksoy", "Korkmaz", "Guler", "Bulut", "Keskin"
  )

  // Africa (Nigeria, Ghana, Kenya, South Africa, Ethiopia, etc.)
  private val africaFirstNames = listOf(
    "Oluwaseun", "Chinedu", "Emeka", "Babajide", "Kofi", "Kwame", "Abebe", "Tadesse", "Tendai", "Sipho",
    "Ngozi", "Chioma", "Amina", "Zola", "Amara", "Fatoumata", "Makena", "Asha", "Adisa", "Folami",
    "Musa", "Abdi", "Jabari", "Kato", "Juma", "Sekou", "Mandla", "Themba", "Thabo", "Bongani"
  )
  private val africaLastNames = listOf(
    "Okafor", "Adeleke", "Mensah", "Diallo", "Traore", "Toure", "Diop", "Sow", "Keita", "Kone",
    "Camara", "Bah", "Balogun", "Adebayo", "Nwosu", "Eze", "Kamau", "Mwangi", "Ochieng", "Ndlovu",
    "Dlamini", "Nkosi", "Khumalo", "Sithole", "Mthembu", "Mokoena", "Chukwu", "Okeke", "Appiah", "Boateng"
  )

  // Universal fallback pool (everyday realistic names)
  private val universalFirstNames = listOf(
    "Daniel", "Michael", "David", "Robert", "Thomas", "Joseph", "Andrew", "Matthew", "Samuel", "Benjamin",
    "Sarah", "Emily", "Hannah", "Rachel", "Rebecca", "Lauren", "Grace", "Claire", "Anna", "Julia",
    "Nathan", "Lucas", "Owen", "Isaac", "Caleb", "Henry", "Adam", "Mark", "Paul", "Peter"
  )
  private val universalLastNames = listOf(
    "Miller", "Anderson", "Parker", "Carter", "Bennett", "Collins", "Stewart", "Morris", "Murphy", "Rogers",
    "Cook", "Morgan", "Bell", "Bailey", "Cooper", "Richardson", "Cox", "Howard", "Ward", "Peterson",
    "Gray", "Watson", "Brooks", "Kelly", "Sanders", "Price", "Hughes", "Foster", "Butler", "Barnes"
  )

  /**
   * Cleans any phone string to digits and leading +
   */
  fun cleanPhoneNumber(raw: String): String {
    val trimmed = raw.trim()
    val hasPlus = trimmed.startsWith("+")
    val digits = trimmed.filter { it.isDigit() }
    return if (hasPlus) "+$digits" else digits
  }

  /**
   * Worldwide ITU Dial Codes mapped by exact dialing prefix (sorted from longest to shortest).
   */
  private val dialingCodeTable = listOf(
    // 3-digit calling codes
    CountryInfo("+880", "Bangladesh", "🇧🇩", "SouthAsia"),
    CountryInfo("+966", "Saudi Arabia", "🇸🇦", "Arab"),
    CountryInfo("+971", "United Arab Emirates", "🇦🇪", "Arab"),
    CountryInfo("+974", "Qatar", "🇶🇦", "Arab"),
    CountryInfo("+965", "Kuwait", "🇰🇼", "Arab"),
    CountryInfo("+968", "Oman", "🇴🇲", "Arab"),
    CountryInfo("+973", "Bahrain", "🇧🇭", "Arab"),
    CountryInfo("+962", "Jordan", "🇯🇴", "Arab"),
    CountryInfo("+961", "Lebanon", "🇱🇧", "Arab"),
    CountryInfo("+963", "Syria", "🇸🇾", "Arab"),
    CountryInfo("+964", "Iraq", "🇮🇶", "Arab"),
    CountryInfo("+967", "Yemen", "🇾🇪", "Arab"),
    CountryInfo("+970", "Palestine", "🇵🇸", "Arab"),
    CountryInfo("+234", "Nigeria", "🇳🇬", "Africa"),
    CountryInfo("+233", "Ghana", "🇬🇭", "Africa"),
    CountryInfo("+254", "Kenya", "🇰🇪", "Africa"),
    CountryInfo("+255", "Tanzania", "🇹🇿", "Africa"),
    CountryInfo("+256", "Uganda", "🇺🇬", "Africa"),
    CountryInfo("+251", "Ethiopia", "🇪🇹", "Africa"),
    CountryInfo("+212", "Morocco", "🇲🇦", "Arab"),
    CountryInfo("+213", "Algeria", "🇩🇿", "Arab"),
    CountryInfo("+216", "Tunisia", "🇹🇳", "Arab"),
    CountryInfo("+218", "Libya", "🇱🇾", "Arab"),
    CountryInfo("+221", "Senegal", "🇸🇳", "Africa"),
    CountryInfo("+225", "Ivory Coast", "🇨🇮", "Africa"),
    CountryInfo("+237", "Cameroon", "🇨🇲", "Africa"),
    CountryInfo("+977", "Nepal", "🇳🇵", "SouthAsia"),
    CountryInfo("+975", "Bhutan", "🇧🇹", "SouthAsia"),
    CountryInfo("+852", "Hong Kong", "🇭🇰", "EastAsia"),
    CountryInfo("+853", "Macau", "🇲🇴", "EastAsia"),
    CountryInfo("+886", "Taiwan", "🇹🇼", "EastAsia"),
    CountryInfo("+855", "Cambodia", "🇰🇭", "SEAsia"),
    CountryInfo("+856", "Laos", "🇱🇦", "SEAsia"),
    CountryInfo("+994", "Azerbaijan", "🇦🇿", "Turkey"),
    CountryInfo("+998", "Uzbekistan", "🇺🇿", "Slavic"),
    CountryInfo("+992", "Tajikistan", "🇹🇯", "Slavic"),
    CountryInfo("+996", "Kyrgyzstan", "🇰🇬", "Slavic"),
    CountryInfo("+380", "Ukraine", "🇺🇦", "Slavic"),
    CountryInfo("+375", "Belarus", "🇧🇾", "Slavic"),
    CountryInfo("+351", "Portugal", "🇵🇹", "Brazil"),
    CountryInfo("+353", "Ireland", "🇮🇪", "UK"),
    CountryInfo("+358", "Finland", "🇫🇮", "Europe"),
    CountryInfo("+354", "Iceland", "🇮🇸", "Europe"),
    CountryInfo("+420", "Czech Republic", "🇨🇿", "Slavic"),
    CountryInfo("+421", "Slovakia", "🇸🇰", "Slavic"),
    CountryInfo("+593", "Ecuador", "🇪🇨", "Hispanic"),
    CountryInfo("+595", "Paraguay", "🇵🇾", "Hispanic"),
    CountryInfo("+598", "Uruguay", "🇺🇾", "Hispanic"),
    CountryInfo("+502", "Guatemala", "🇬🇹", "Hispanic"),
    CountryInfo("+503", "El Salvador", "🇸🇻", "Hispanic"),
    CountryInfo("+504", "Honduras", "🇭🇳", "Hispanic"),
    CountryInfo("+505", "Nicaragua", "🇳🇮", "Hispanic"),
    CountryInfo("+506", "Costa Rica", "🇨🇷", "Hispanic"),
    CountryInfo("+507", "Panama", "🇵🇦", "Hispanic"),

    // 2-digit calling codes
    CountryInfo("+91", "India", "🇮🇳", "India"),
    CountryInfo("+92", "Pakistan", "🇵🇰", "Pakistan"),
    CountryInfo("+93", "Afghanistan", "🇦🇫", "Pakistan"),
    CountryInfo("+94", "Sri Lanka", "🇱🇰", "India"),
    CountryInfo("+95", "Myanmar", "🇲🇲", "SEAsia"),
    CountryInfo("+98", "Iran", "🇮🇷", "Arab"),
    CountryInfo("+90", "Turkey", "🇹🇷", "Turkey"),
    CountryInfo("+81", "Japan", "🇯🇵", "Japan"),
    CountryInfo("+82", "South Korea", "🇰🇷", "Korea"),
    CountryInfo("+84", "Vietnam", "🇻🇳", "Vietnam"),
    CountryInfo("+86", "China", "🇨🇳", "EastAsia"),
    CountryInfo("+60", "Malaysia", "🇲🇾", "Malaysia"),
    CountryInfo("+61", "Australia", "🇦🇺", "UK"),
    CountryInfo("+62", "Indonesia", "🇮🇩", "Indonesia"),
    CountryInfo("+63", "Philippines", "🇵🇭", "Philippines"),
    CountryInfo("+64", "New Zealand", "🇳🇿", "UK"),
    CountryInfo("+65", "Singapore", "🇸🇬", "Malaysia"),
    CountryInfo("+66", "Thailand", "🇹🇭", "Thailand"),
    CountryInfo("+55", "Brazil", "🇧🇷", "Brazil"),
    CountryInfo("+54", "Argentina", "🇦🇷", "Hispanic"),
    CountryInfo("+52", "Mexico", "🇲🇽", "Hispanic"),
    CountryInfo("+57", "Colombia", "🇨🇴", "Hispanic"),
    CountryInfo("+56", "Chile", "🇨🇱", "Hispanic"),
    CountryInfo("+51", "Peru", "🇵🇪", "Hispanic"),
    CountryInfo("+58", "Venezuela", "🇻🇪", "Hispanic"),
    CountryInfo("+49", "Germany", "🇩🇪", "Germany"),
    CountryInfo("+44", "United Kingdom", "🇬🇧", "UK"),
    CountryInfo("+33", "France", "🇫🇷", "France"),
    CountryInfo("+39", "Italy", "🇮🇹", "Italy"),
    CountryInfo("+34", "Spain", "🇪🇸", "Hispanic"),
    CountryInfo("+48", "Poland", "🇵🇱", "Slavic"),
    CountryInfo("+46", "Sweden", "🇸🇪", "Europe"),
    CountryInfo("+47", "Norway", "🇳🇴", "Europe"),
    CountryInfo("+45", "Denmark", "🇩🇰", "Europe"),
    CountryInfo("+43", "Austria", "🇦🇹", "Germany"),
    CountryInfo("+41", "Switzerland", "🇨🇭", "Germany"),
    CountryInfo("+32", "Belgium", "🇧🇪", "France"),
    CountryInfo("+31", "Netherlands", "🇳🇱", "Germany"),
    CountryInfo("+30", "Greece", "🇬🇷", "Europe"),
    CountryInfo("+40", "Romania", "🇷🇴", "Slavic"),
    CountryInfo("+20", "Egypt", "🇪🇬", "Arab"),
    CountryInfo("+27", "South Africa", "🇿🇦", "Africa"),

    // 1-digit calling codes
    CountryInfo("+7", "Russia / Kazakhstan", "🇷🇺", "Slavic"),
    CountryInfo("+1", "United States / Canada", "🇺🇸", "USA")
  )

  /**
   * Detects country information based on phone number.
   * Handles local prefixes (e.g. Bangladesh 013-019), leading +, or pure international codes.
   */
  fun detectCountry(rawNumber: String): CountryInfo {
    val clean = cleanPhoneNumber(rawNumber)
    val number = if (clean.startsWith("+")) clean.substring(1) else clean

    if (number.isEmpty()) {
      return CountryInfo("+", "International", "🌐", "Global")
    }

    // Special Bangladesh check: standard local mobile prefixes start with 01
    if (number.startsWith("01") || number.startsWith("880")) {
      return CountryInfo("+880", "Bangladesh", "🇧🇩", "SouthAsia")
    }

    // Match against ITU dialing code table
    for (info in dialingCodeTable) {
      val codeDigits = info.dialCode.removePrefix("+")
      if (number.startsWith(codeDigits)) {
        return info
      }
    }

    return CountryInfo("+", "International", "🌐", "Global")
  }

  /**
   * Generates realistic, diverse First Name and Last Name corresponding to the phone number's country.
   * Leverages culturally authentic regional pools and dynamic combinations so names are never repetitive.
   */
  fun generateNamesForNumber(
    phoneNumber: String,
    random: Random = Random.Default
  ): Pair<String, String> {
    val country = detectCountry(phoneNumber)
    val (firstList, lastList) = when (country.regionGroup) {
      "SouthAsia" -> bangladeshFirstNames to bangladeshLastNames
      "India" -> indiaFirstNames to indiaLastNames
      "Pakistan" -> pakistanFirstNames to pakistanLastNames
      "Arab" -> arabFirstNames to arabLastNames
      "Indonesia" -> indonesiaFirstNames to indonesiaLastNames
      "Malaysia" -> malaysiaFirstNames to malaysiaLastNames
      "Philippines" -> philippinesFirstNames to philippinesLastNames
      "Vietnam" -> vietnamFirstNames to vietnamLastNames
      "Thailand" -> thailandFirstNames to thailandLastNames
      "EastAsia" -> eastAsiaFirstNames to eastAsiaLastNames
      "Japan" -> japanFirstNames to japanLastNames
      "Korea" -> koreaFirstNames to koreaLastNames
      "USA" -> usaFirstNames to usaLastNames
      "UK" -> ukFirstNames to ukLastNames
      "Hispanic" -> hispanicFirstNames to hispanicLastNames
      "Brazil" -> brazilFirstNames to brazilLastNames
      "France" -> franceFirstNames to franceLastNames
      "Germany" -> germanyFirstNames to germanyLastNames
      "Italy" -> italyFirstNames to italyLastNames
      "Slavic" -> russiaFirstNames to russiaLastNames
      "Turkey" -> turkeyFirstNames to turkeyLastNames
      "Africa" -> africaFirstNames to africaLastNames
      else -> (usaFirstNames + universalFirstNames) to (usaLastNames + universalLastNames)
    }

    val firstName = firstList[random.nextInt(firstList.size)]
    val lastName = lastList[random.nextInt(lastList.size)]
    return firstName to lastName
  }
}
