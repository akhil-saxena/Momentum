package com.momentum.app.util

import com.momentum.app.data.model.Quote

val LOCAL_QUOTES = listOf(
    // ── Aristotle ──
    Quote("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Aristotle"),
    Quote("Quality is not an act, it is a habit.", "Aristotle"),
    Quote("The roots of education are bitter, but the fruit is sweet.", "Aristotle"),
    Quote("Patience is bitter, but its fruit is sweet.", "Aristotle"),
    Quote("It is during our darkest moments that we must focus to see the light.", "Aristotle"),
    Quote("Knowing yourself is the beginning of all wisdom.", "Aristotle"),

    // ── Seneca ──
    Quote("It is not that we have a short time to live, but that we waste a great deal of it.", "Seneca"),
    Quote("Luck is what happens when preparation meets opportunity.", "Seneca"),
    Quote("Difficulties strengthen the mind, as labor does the body.", "Seneca"),
    Quote("Begin at once to live, and count each separate day as a separate life.", "Seneca"),
    Quote("We suffer more in imagination than in reality.", "Seneca"),
    Quote("While we wait for life, life passes.", "Seneca"),
    Quote("It is not because things are difficult that we do not dare; it is because we do not dare that they are difficult.", "Seneca"),
    Quote("Every new beginning comes from some other beginning\u2019s end.", "Seneca"),

    // ── Marcus Aurelius ──
    Quote("The impediment to action advances action. What stands in the way becomes the way.", "Marcus Aurelius"),
    Quote("You have power over your mind, not outside events. Realize this, and you will find strength.", "Marcus Aurelius"),
    Quote("Waste no more time arguing about what a good man should be. Be one.", "Marcus Aurelius"),
    Quote("The happiness of your life depends upon the quality of your thoughts.", "Marcus Aurelius"),
    Quote("When you arise in the morning, think of what a precious privilege it is to be alive.", "Marcus Aurelius"),
    Quote("Very little is needed to make a happy life; it is all within yourself, in your way of thinking.", "Marcus Aurelius"),
    Quote("Dwell on the beauty of life. Watch the stars, and see yourself running with them.", "Marcus Aurelius"),

    // ── Epictetus ──
    Quote("First say to yourself what you would be; and then do what you have to do.", "Epictetus"),
    Quote("No great thing is created suddenly.", "Epictetus"),
    Quote("It is not what happens to you, but how you react to it that matters.", "Epictetus"),
    Quote("Make the best use of what is in your power, and take the rest as it happens.", "Epictetus"),
    Quote("Progress is not achieved by luck or accident, but by working on yourself daily.", "Epictetus"),

    // ── Confucius ──
    Quote("It does not matter how slowly you go as long as you do not stop.", "Confucius"),
    Quote("The man who moves a mountain begins by carrying away small stones.", "Confucius"),
    Quote("A journey of a thousand miles begins with a single step.", "Lao Tzu"),
    Quote("Our greatest glory is not in never falling, but in rising every time we fall.", "Confucius"),
    Quote("He who conquers himself is the mightiest warrior.", "Confucius"),

    // ── Lao Tzu ──
    Quote("The way to do is to be.", "Lao Tzu"),
    Quote("Do the difficult things while they are easy; do the great things while they are small.", "Lao Tzu"),
    Quote("Nature does not hurry, yet everything is accomplished.", "Lao Tzu"),
    Quote("When I let go of what I am, I become what I might be.", "Lao Tzu"),

    // ── James Clear ──
    Quote("Every action you take is a vote for the type of person you wish to become.", "James Clear"),
    Quote("You do not rise to the level of your goals. You fall to the level of your systems.", "James Clear"),
    Quote("Habits are the compound interest of self-improvement.", "James Clear"),
    Quote("The task of breaking a bad habit is like uprooting a powerful oak within us.", "James Clear"),
    Quote("Getting one percent better every day counts for a lot in the long run.", "James Clear"),
    Quote("The most effective way to change your habits is to focus not on what you want to achieve, but on who you wish to become.", "James Clear"),
    Quote("Be the designer of your world and not merely the consumer of it.", "James Clear"),
    Quote("Time magnifies the margin between success and failure. Good habits make time your ally; bad habits make time your enemy.", "James Clear"),
    Quote("You should be far more concerned with your current trajectory than with your current results.", "James Clear"),
    Quote("Missing once is an accident. Missing twice is the start of a new habit.", "James Clear"),

    // ── Cal Newport ──
    Quote("Clarity about what matters provides clarity about what does not.", "Cal Newport"),
    Quote("If you do not produce, you will not thrive\u2014no matter how skilled or talented you are.", "Cal Newport"),
    Quote("Deep work is the ability to focus without distraction on a cognitively demanding task.", "Cal Newport"),
    Quote("Two core abilities for thriving: the ability to quickly master hard things and to produce at an elite level.", "Cal Newport"),

    // ── Ryan Holiday ──
    Quote("The obstacle is the way.", "Ryan Holiday"),
    Quote("Discipline is the root quality that makes all other growth possible.", "Ryan Holiday"),
    Quote("You never know which swing will hit the ball out of the park, so you have to show up for batting practice every day.", "Ryan Holiday"),
    Quote("Ego is the enemy of what you want and of what you have.", "Ryan Holiday"),
    Quote("Stillness is the key to all great achievement.", "Ryan Holiday"),

    // ── BJ Fogg ──
    Quote("People change best by feeling good, not by feeling bad.", "BJ Fogg"),
    Quote("Take a small step and succeed rather than take a big step and fail.", "BJ Fogg"),
    Quote("Simplicity changes behavior. Make the habit tiny and it becomes automatic.", "BJ Fogg"),
    Quote("The easier you make the first step, the more likely you are to keep going.", "BJ Fogg"),

    // ── Kobe Bryant ──
    Quote("Everything negative\u2014pressure, challenges\u2014is all an opportunity for me to rise.", "Kobe Bryant"),
    Quote("The moment you give up is the moment you let someone else win.", "Kobe Bryant"),
    Quote("I have nothing in common with lazy people who blame others for their lack of success.", "Kobe Bryant"),
    Quote("Rest at the end, not in the middle.", "Kobe Bryant"),
    Quote("Great things come from hard work and perseverance. No excuses.", "Kobe Bryant"),

    // ── Michael Jordan ──
    Quote("Some people want it to happen, some wish it would happen, others make it happen.", "Michael Jordan"),
    Quote("I have failed over and over and over again in my life. And that is why I succeed.", "Michael Jordan"),
    Quote("Obstacles do not have to stop you. If you run into a wall, do not turn around and give up.", "Michael Jordan"),
    Quote("The key to success is failure.", "Michael Jordan"),
    Quote("I can accept failure. Everyone fails at something. But I cannot accept not trying.", "Michael Jordan"),

    // ── Vince Lombardi ──
    Quote("The only place success comes before work is in the dictionary.", "Vince Lombardi"),
    Quote("Winners never quit and quitters never win.", "Vince Lombardi"),
    Quote("Perfection is not attainable, but if we chase perfection we can catch excellence.", "Vince Lombardi"),
    Quote("It is not whether you get knocked down; it is whether you get up.", "Vince Lombardi"),
    Quote("The difference between a successful person and others is not a lack of strength, not a lack of knowledge, but rather a lack of will.", "Vince Lombardi"),

    // ── Muhammad Ali ──
    Quote("I hated every minute of training, but I said: do not quit. Suffer now and live the rest of your life as a champion.", "Muhammad Ali"),
    Quote("He who is not courageous enough to take risks will accomplish nothing in life.", "Muhammad Ali"),
    Quote("The fight is won or lost far away from witnesses\u2014behind the lines, in the gym, and out there on the road.", "Muhammad Ali"),
    Quote("It is the repetition of affirmations that leads to belief. And once that belief becomes a deep conviction, things begin to happen.", "Muhammad Ali"),

    // ── Steve Jobs ──
    Quote("The people who are crazy enough to think they can change the world are the ones who do.", "Steve Jobs"),
    Quote("Your work is going to fill a large part of your life, and the only way to be truly satisfied is to do what you believe is great work.", "Steve Jobs"),
    Quote("Stay hungry, stay foolish.", "Steve Jobs"),
    Quote("Have the courage to follow your heart and intuition. They somehow already know what you truly want to become.", "Steve Jobs"),
    Quote("Innovation distinguishes between a leader and a follower.", "Steve Jobs"),

    // ── Jeff Bezos ──
    Quote("Your brand is what people say about you when you are not in the room.", "Jeff Bezos"),
    Quote("In the end, we are our choices. Build yourself a great story.", "Jeff Bezos"),
    Quote("Life is too short to hang out with people who are not resourceful.", "Jeff Bezos"),
    Quote("I knew that if I failed I would not regret that, but I knew the one thing I might regret is not trying.", "Jeff Bezos"),

    // ── Satya Nadella ──
    Quote("Do not be a know-it-all; be a learn-it-all.", "Satya Nadella"),
    Quote("The true scarce commodity of the future will be human attention.", "Satya Nadella"),
    Quote("Our industry does not respect tradition\u2014it only respects innovation.", "Satya Nadella"),

    // ── Warren Buffett ──
    Quote("The difference between successful people and really successful people is that really successful people say no to almost everything.", "Warren Buffett"),
    Quote("Someone is sitting in the shade today because someone planted a tree a long time ago.", "Warren Buffett"),
    Quote("Chains of habit are too light to be felt until they are too heavy to be broken.", "Warren Buffett"),

    // ── Elon Musk ──
    Quote("When something is important enough, you do it even if the odds are not in your favor.", "Elon Musk"),
    Quote("Persistence is very important. You should not give up unless you are forced to give up.", "Elon Musk"),

    // ── Stephen King ──
    Quote("Amateurs sit and wait for inspiration; the rest of us just get up and go to work.", "Stephen King"),
    Quote("Talent is cheaper than table salt. What separates the talented individual from the successful one is a lot of hard work.", "Stephen King"),
    Quote("The scariest moment is always just before you start.", "Stephen King"),

    // ── Maya Angelou ──
    Quote("Nothing will work unless you do.", "Maya Angelou"),
    Quote("We delight in the beauty of the butterfly, but rarely admit the changes it has gone through to achieve that beauty.", "Maya Angelou"),
    Quote("If you are always trying to be normal, you will never know how amazing you can be.", "Maya Angelou"),
    Quote("Do the best you can until you know better. Then when you know better, do better.", "Maya Angelou"),
    Quote("There is no greater agony than bearing an untold story inside you.", "Maya Angelou"),

    // ── Paulo Coelho ──
    Quote("And when you want something, all the universe conspires in helping you to achieve it.", "Paulo Coelho"),
    Quote("The secret of life is to fall seven times and to get up eight times.", "Paulo Coelho"),
    Quote("One day you will wake up and there will not be any more time to do the things you have always wanted. Do it now.", "Paulo Coelho"),

    // ── Albert Einstein ──
    Quote("Insanity is doing the same thing over and over and expecting different results.", "Unknown"),
    Quote("Life is like riding a bicycle. To keep your balance, you must keep moving.", "Albert Einstein"),
    Quote("Strive not to be a success, but rather to be of value.", "Albert Einstein"),
    Quote("In the middle of difficulty lies opportunity.", "Albert Einstein"),
    Quote("Imagination is more important than knowledge.", "Albert Einstein"),
    Quote("I have no special talents. I am only passionately curious.", "Albert Einstein"),

    // ── Richard Feynman ──
    Quote("The first principle is that you must not fool yourself\u2014and you are the easiest person to fool.", "Richard Feynman"),
    Quote("Study hard what interests you the most in the most undisciplined, irreverent, and original manner possible.", "Richard Feynman"),
    Quote("I would rather have questions that cannot be answered than answers that cannot be questioned.", "Richard Feynman"),

    // ── Marie Curie ──
    Quote("Nothing in life is to be feared; it is only to be understood. Now is the time to understand more so that we may fear less.", "Marie Curie"),
    Quote("I was taught that the way of progress was neither swift nor easy.", "Marie Curie"),
    Quote("Be less curious about people and more curious about ideas.", "Marie Curie"),

    // ── Winston Churchill ──
    Quote("Success is not final, failure is not fatal: it is the courage to continue that counts.", "Winston Churchill"),
    Quote("If you are going through hell, keep going.", "Winston Churchill"),
    Quote("Continuous effort\u2014not strength or intelligence\u2014is the key to unlocking our potential.", "Winston Churchill"),
    Quote("Success is stumbling from failure to failure with no loss of enthusiasm.", "Winston Churchill"),

    // ── Theodore Roosevelt ──
    Quote("Do what you can, with what you have, where you are.", "Theodore Roosevelt"),
    Quote("Believe you can and you are halfway there.", "Theodore Roosevelt"),
    Quote("It is hard to fail, but it is worse never to have tried to succeed.", "Theodore Roosevelt"),
    Quote("Nothing worth having comes easy.", "Theodore Roosevelt"),

    // ── Nelson Mandela ──
    Quote("It always seems impossible until it is done.", "Nelson Mandela"),
    Quote("I never lose. I either win or learn.", "Nelson Mandela"),
    Quote("The greatest glory in living lies not in never falling, but in rising every time we fall.", "Nelson Mandela"),

    // ── Mahatma Gandhi ──
    Quote("Be the change that you wish to see in the world.", "Mahatma Gandhi"),
    Quote("Strength does not come from physical capacity. It comes from an indomitable will.", "Mahatma Gandhi"),
    Quote("The future depends on what you do today.", "Mahatma Gandhi"),
    Quote("Live as if you were to die tomorrow. Learn as if you were to live forever.", "Mahatma Gandhi"),

    // ── Martin Luther King Jr. ──
    Quote("If you cannot fly then run, if you cannot run then walk, if you cannot walk then crawl, but whatever you do you have to keep moving forward.", "Martin Luther King Jr."),
    Quote("The time is always right to do what is right.", "Martin Luther King Jr."),
    Quote("Take the first step in faith. You do not have to see the whole staircase, just take the first step.", "Martin Luther King Jr."),

    // ── Bruce Lee ──
    Quote("I fear not the man who has practiced 10,000 kicks once, but I fear the man who has practiced one kick 10,000 times.", "Bruce Lee"),
    Quote("Do not pray for an easy life; pray for the strength to endure a difficult one.", "Bruce Lee"),
    Quote("Absorb what is useful, discard what is useless, and add what is specifically your own.", "Bruce Lee"),
    Quote("Long-term consistency trumps short-term intensity.", "Bruce Lee"),
    Quote("A goal is not always meant to be reached; it often serves simply as something to aim at.", "Bruce Lee"),

    // ── Oprah Winfrey ──
    Quote("Turn your wounds into wisdom.", "Oprah Winfrey"),
    Quote("The biggest adventure you can take is to live the life of your dreams.", "Oprah Winfrey"),
    Quote("You become what you believe.", "Oprah Winfrey"),
    Quote("Where there is no struggle, there is no strength.", "Oprah Winfrey"),

    // ── Jim Rohn ──
    Quote("Discipline is the bridge between goals and accomplishment.", "Jim Rohn"),
    Quote("We must all suffer one of two things: the pain of discipline or the pain of regret.", "Jim Rohn"),
    Quote("Success is nothing more than a few simple disciplines, practiced every day.", "Jim Rohn"),
    Quote("Either you run the day, or the day runs you.", "Jim Rohn"),
    Quote("Do not wish it were easier; wish you were better.", "Jim Rohn"),
    Quote("If you are not willing to risk the unusual, you will have to settle for the ordinary.", "Jim Rohn"),
    Quote("Motivation is what gets you started. Habit is what keeps you going.", "Jim Rohn"),

    // ── Tony Robbins ──
    Quote("It is in your moments of decision that your destiny is shaped.", "Tony Robbins"),
    Quote("Setting goals is the first step in turning the invisible into the visible.", "Tony Robbins"),
    Quote("The path to success is to take massive, determined action.", "Tony Robbins"),
    Quote("Progress equals happiness.", "Tony Robbins"),

    // ── Napoleon Hill ──
    Quote("A goal is a dream with a deadline.", "Napoleon Hill"),
    Quote("Strength and growth come only through continuous effort and struggle.", "Napoleon Hill"),
    Quote("Do not wait. The time will never be just right.", "Napoleon Hill"),
    Quote("Whatever the mind can conceive and believe, it can achieve.", "Napoleon Hill"),

    // ── Zig Ziglar ──
    Quote("You do not have to be great to start, but you have to start to be great.", "Zig Ziglar"),
    Quote("People often say that motivation does not last. Well, neither does bathing\u2014that is why we recommend it daily.", "Zig Ziglar"),
    Quote("What you get by achieving your goals is not as important as what you become by achieving your goals.", "Zig Ziglar"),
    Quote("Lack of direction, not lack of time, is the problem. We all have twenty-four hour days.", "Zig Ziglar"),

    // ── Henry David Thoreau ──
    Quote("Go confidently in the direction of your dreams. Live the life you have imagined.", "Henry David Thoreau"),
    Quote("What you get by achieving your goals is not as important as what you become.", "Henry David Thoreau"),
    Quote("Success usually comes to those who are too busy to be looking for it.", "Henry David Thoreau"),

    // ── Ralph Waldo Emerson ──
    Quote("The only person you are destined to become is the person you decide to be.", "Ralph Waldo Emerson"),
    Quote("What lies behind us and what lies before us are tiny matters compared to what lies within us.", "Ralph Waldo Emerson"),
    Quote("That which we persist in doing becomes easier to do, not that the nature of the thing has changed but that our power to do has increased.", "Ralph Waldo Emerson"),
    Quote("Dare to live the life you have dreamed for yourself.", "Ralph Waldo Emerson"),

    // ── William James ──
    Quote("Act as if what you do makes a difference. It does.", "William James"),
    Quote("All our life, so far as it has definite form, is but a mass of habits.", "William James"),
    Quote("The greatest weapon against stress is our ability to choose one thought over another.", "William James"),

    // ── Samuel Beckett ──
    Quote("Ever tried. Ever failed. No matter. Try again. Fail again. Fail better.", "Samuel Beckett"),

    // ── Viktor Frankl ──
    Quote("When we are no longer able to change a situation, we are challenged to change ourselves.", "Viktor Frankl"),
    Quote("Those who have a why to live can bear with almost any how.", "Viktor Frankl"),

    // ── Benjamin Franklin ──
    Quote("Energy and persistence conquer all things.", "Benjamin Franklin"),
    Quote("An investment in knowledge pays the best interest.", "Benjamin Franklin"),
    Quote("By failing to prepare, you are preparing to fail.", "Benjamin Franklin"),
    Quote("Well done is better than well said.", "Benjamin Franklin"),

    // ── Thomas Edison ──
    Quote("Our greatest weakness lies in giving up. The most certain way to succeed is always to try just one more time.", "Thomas Edison"),
    Quote("I have not failed. I have just found 10,000 ways that will not work.", "Thomas Edison"),
    Quote("There is no substitute for hard work.", "Thomas Edison"),
    Quote("Genius is one percent inspiration and ninety-nine percent perspiration.", "Thomas Edison"),

    // ── Walt Disney ──
    Quote("The way to get started is to quit talking and begin doing.", "Walt Disney"),
    Quote("All our dreams can come true if we have the courage to pursue them.", "Walt Disney"),

    // ── Helen Keller ──
    Quote("Alone we can do so little; together we can do so much.", "Helen Keller"),
    Quote("Optimism is the faith that leads to achievement. Nothing can be done without hope and confidence.", "Helen Keller"),
    Quote("The only way to the other side is through.", "Helen Keller"),

    // ── C.S. Lewis ──
    Quote("You are never too old to set another goal or to dream a new dream.", "C.S. Lewis"),
    Quote("Hardships often prepare ordinary people for an extraordinary destiny.", "C.S. Lewis"),

    // ── Mark Twain ──
    Quote("The secret of getting ahead is getting started.", "Mark Twain"),
    Quote("Twenty years from now you will be more disappointed by the things you did not do than by the ones you did.", "Mark Twain"),
    Quote("Continuous improvement is better than delayed perfection.", "Mark Twain"),

    // ── Robin Sharma ──
    Quote("Small daily improvements over time lead to stunning results.", "Robin Sharma"),
    Quote("Victims make excuses. Leaders deliver results.", "Robin Sharma"),
    Quote("Your days are your life in miniature. As you live your hours, so you create your years.", "Robin Sharma"),
    Quote("Consistency is the mother of mastery.", "Robin Sharma"),

    // ── David Goggins ──
    Quote("You are in danger of living a life so comfortable and soft that you will die without ever realizing your true potential.", "David Goggins"),
    Quote("Motivation is crap. Motivation comes and goes. When you are driven, whatever is in front of you will get destroyed.", "David Goggins"),
    Quote("We do not rise to the level of our expectations; we fall to the level of our training.", "David Goggins"),
    Quote("Suffering is the true test of life.", "David Goggins"),
    Quote("The only way to grow is to get comfortable being uncomfortable.", "David Goggins"),

    // ── Jocko Willink ──
    Quote("Discipline equals freedom.", "Jocko Willink"),
    Quote("Do not expect to be motivated every day to get out there and make things happen. You will not be. Do not count on motivation. Count on discipline.", "Jocko Willink"),
    Quote("The more you practice, the better you get, the more freedom you have to create.", "Jocko Willink"),

    // ── Jordan Peterson ──
    Quote("Compare yourself to who you were yesterday, not to who someone else is today.", "Jordan Peterson"),
    Quote("Set your house in perfect order before you criticize the world.", "Jordan Peterson"),

    // ── Tim Ferriss ──
    Quote("Focus on being productive instead of busy.", "Tim Ferriss"),
    Quote("What we fear doing most is usually what we most need to do.", "Tim Ferriss"),
    Quote("A person\u2019s success in life can usually be measured by the number of uncomfortable conversations they are willing to have.", "Tim Ferriss"),

    // ── Brene Brown ──
    Quote("Vulnerability is not winning or losing; it is having the courage to show up when you cannot control the outcome.", "Brene Brown"),
    Quote("You cannot get to courage without walking through vulnerability.", "Brene Brown"),

    // ── Angela Duckworth ──
    Quote("Grit is passion and perseverance for very long-term goals.", "Angela Duckworth"),
    Quote("Enthusiasm is common. Endurance is rare.", "Angela Duckworth"),
    Quote("Our potential is one thing. What we do with it is quite another.", "Angela Duckworth"),

    // ── Carol Dweck ──
    Quote("Becoming is better than being.", "Carol Dweck"),
    Quote("The view you adopt for yourself profoundly affects the way you lead your life.", "Carol Dweck"),
    Quote("No matter what your ability is, effort is what ignites that ability and turns it into accomplishment.", "Carol Dweck"),

    // ── Simon Sinek ──
    Quote("The goal is not to be perfect by the end. The goal is to be better today.", "Simon Sinek"),
    Quote("Working hard for something we do not care about is called stress. Working hard for something we love is called passion.", "Simon Sinek"),
    Quote("People do not buy what you do; they buy why you do it.", "Simon Sinek"),

    // ── Athletes ──
    Quote("Hard work beats talent when talent does not work hard.", "Tim Notke"),
    Quote("Greatness is not given; it is earned in the moments when nobody is watching.", "Serena Williams"),
    Quote("You miss 100 percent of the shots you never take.", "Wayne Gretzky"),
    Quote("Set your goals high, and do not stop until you get there.", "Bo Jackson"),
    Quote("The more difficult the victory, the greater the happiness in winning.", "Pele"),
    Quote("Success is where preparation and opportunity meet.", "Bobby Unser"),

    // ── Miyamoto Musashi ──
    Quote("There is nothing outside of yourself that can ever enable you to get better, stronger, richer, quicker, or smarter. Everything is within.", "Miyamoto Musashi"),
    Quote("Think lightly of yourself and deeply of the world.", "Miyamoto Musashi"),

    // ── Rumi ──
    Quote("Yesterday I was clever, so I wanted to change the world. Today I am wise, so I am changing myself.", "Rumi"),
    Quote("The wound is the place where the light enters you.", "Rumi"),
    Quote("As you start to walk on the way, the way appears.", "Rumi"),

    // ── Sun Tzu ──
    Quote("Victorious warriors win first and then go to war, while defeated warriors go to war first and then seek to win.", "Sun Tzu"),
    Quote("In the midst of chaos, there is also opportunity.", "Sun Tzu"),

    // ── Japanese Proverbs ──
    Quote("Fall seven times, stand up eight.", "Japanese Proverb"),
    Quote("Vision without action is a daydream. Action without vision is a nightmare.", "Japanese Proverb"),

    // ── Proverbs & Anonymous ──
    Quote("The best time to plant a tree was twenty years ago. The second best time is now.", "Chinese Proverb"),
    Quote("A smooth sea never made a skilled sailor.", "Franklin D. Roosevelt"),
    Quote("Rome was not built in a day, but they were laying bricks every hour.", "John Heywood"),

    // ── Oscar Wilde ──
    Quote("Be yourself; everyone else is already taken.", "Oscar Wilde"),

    // ── Naval Ravikant ──
    Quote("The trick to doing anything is first cultivating a desire for it.", "Naval Ravikant"),
    Quote("If you cannot see yourself working with someone for life, do not work with them for a day.", "Naval Ravikant"),

    // ── Derek Sivers ──
    Quote("If more information was the answer, then we would all be billionaires with perfect abs.", "Derek Sivers"),

    // ── George Bernard Shaw ──
    Quote("Life is not about finding yourself. Life is about creating yourself.", "George Bernard Shaw"),
    Quote("Progress is impossible without change, and those who cannot change their minds cannot change anything.", "George Bernard Shaw"),

    // ── Will Smith ──
    Quote("The separation of talent and skill is one of the greatest misunderstood concepts. Talent you have naturally. Skill is only developed by hours of beating on your craft.", "Will Smith"),

    // ── Denzel Washington ──
    Quote("Without commitment, you will never start. Without consistency, you will never finish.", "Denzel Washington"),
    Quote("Dreams without goals are just dreams, and they ultimately fuel disappointment.", "Denzel Washington"),

    // ── Les Brown ──
    Quote("You do not have to be great to get started, but you have to get started to be great.", "Les Brown"),
    Quote("Shoot for the moon. Even if you miss, you will land among the stars.", "Les Brown"),

    // ── John Wooden ──
    Quote("Do not let what you cannot do interfere with what you can do.", "John Wooden"),
    Quote("Make each day your masterpiece.", "John Wooden"),
    Quote("Things turn out best for the people who make the best of the way things turn out.", "John Wooden"),
    Quote("Success comes from knowing that you did your best to become the best that you are capable of becoming.", "John Wooden"),

    // ── Bill Gates ──
    Quote("Most people overestimate what they can do in one year and underestimate what they can do in ten years.", "Bill Gates"),
    Quote("It is fine to celebrate success, but it is more important to heed the lessons of failure.", "Bill Gates"),

    // ── Peter Drucker ──
    Quote("What gets measured gets managed.", "Peter Drucker"),
    Quote("The best way to predict the future is to create it.", "Peter Drucker"),
    Quote("Efficiency is doing things right; effectiveness is doing the right things.", "Peter Drucker"),

    // ── Mary Oliver ──
    Quote("Tell me, what is it you plan to do with your one wild and precious life?", "Mary Oliver"),

    // ── Dalai Lama ──
    Quote("Happiness is not something ready-made. It comes from your own actions.", "Dalai Lama"),

    // ── Thich Nhat Hanh ──
    Quote("The present moment is filled with joy and happiness. If you are attentive, you will see it.", "Thich Nhat Hanh"),

    // ── Haruki Murakami ──
    Quote("Pain is inevitable. Suffering is optional.", "Haruki Murakami"),

    // ── Annie Dillard ──
    Quote("How we spend our days is, of course, how we spend our lives.", "Annie Dillard"),

    // ── Charles Duhigg ──
    Quote("Change might not be fast and it is not always easy. But with time and effort, almost any habit can be reshaped.", "Charles Duhigg"),
    Quote("Small wins are a steady application of a small advantage.", "Charles Duhigg"),

    // ── Seth Godin ──
    Quote("The only thing worse than starting something and failing is not starting something.", "Seth Godin"),
    Quote("Instead of wondering when your next vacation is, maybe you should set up a life you do not need to escape from.", "Seth Godin"),

    // ── Steven Pressfield ──
    Quote("The most important thing about art is to work. Nothing else matters except sitting down every day and trying.", "Steven Pressfield"),
    Quote("The amateur believes he must first overcome his fear; then he can do his work. The professional knows that fear can never be overcome.", "Steven Pressfield"),

    // ── Toni Morrison ──
    Quote("If there is a book that you want to read, but it has not been written yet, then you must write it.", "Toni Morrison"),

    // ── Friedrich Nietzsche ──
    Quote("He who has a why to live for can bear almost any how.", "Friedrich Nietzsche"),
    Quote("That which does not kill us makes us stronger.", "Friedrich Nietzsche"),

    // ── Socrates ──
    Quote("The unexamined life is not worth living.", "Socrates"),
    Quote("The secret of change is to focus all of your energy not on fighting the old, but on building the new.", "Socrates"),

    // ── Leonardo da Vinci ──
    Quote("It had long since come to my attention that people of accomplishment rarely sat back and let things happen to them. They went out and happened to things.", "Leonardo da Vinci"),

    // ── Michelangelo ──
    Quote("The greatest danger for most of us is not that our aim is too high and we miss it, but that it is too low and we reach it.", "Michelangelo"),

    // ── Isaac Newton ──
    Quote("If I have seen further, it is by standing on the shoulders of giants.", "Isaac Newton"),

    // ── Charles Darwin ──
    Quote("It is not the strongest of the species that survives, nor the most intelligent, but the one most responsive to change.", "Charles Darwin"),

    // ── Original / Anonymous motivational quotes ──
    Quote("Show up. Do the work. Let the results follow.", "Unknown"),
    Quote("Consistency is louder than intensity.", "Unknown"),
    Quote("You are one decision away from a completely different life.", "Unknown"),
    Quote("Start before you are ready. Learn as you go.", "Unknown"),
    Quote("Every expert was once a beginner. Every master was once a disaster.", "Unknown"),
    Quote("Discipline is choosing between what you want now and what you want most.", "Unknown"),
    Quote("Your habits will determine your future. Choose them wisely.", "Unknown"),
    Quote("Stop waiting for Monday, January, or next year. Start now.", "Unknown"),
    Quote("A year from now you will wish you had started today.", "Unknown"),
    Quote("Small steps every day lead to big transformations.", "Unknown"),
    Quote("The only bad workout is the one that did not happen.", "Unknown"),
    Quote("You will never always be motivated, so you must learn to be disciplined.", "Unknown"),
    Quote("When you feel like quitting, think about why you started.", "Unknown"),
    Quote("Progress, not perfection, is the goal.", "Unknown"),
    Quote("One percent better every day is 37 times better in a year.", "Unknown"),
    Quote("The pain of discipline weighs ounces. The pain of regret weighs tons.", "Unknown"),
    Quote("Your future self will thank you for the work you put in today.", "Unknown"),
    Quote("Do not count the days. Make the days count.", "Unknown"),
    Quote("Success is built on daily habits, not once-in-a-lifetime transformations.", "Unknown"),
    Quote("Momentum builds one rep at a time.", "Unknown"),
)
