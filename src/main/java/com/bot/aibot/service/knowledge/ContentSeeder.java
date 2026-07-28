package com.bot.aibot.service.knowledge;

import com.bot.aibot.config.RagConfig;
import com.bot.aibot.model.KnowledgeEntry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 知识库播种器 — 启动时自动填入儿童学习内容
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContentSeeder implements CommandLineRunner {

    private final ContentManager contentManager;
    private final RagConfig ragConfig;
    private final VaultKnowledgeLoader vaultLoader;

    @Override
    public void run(String... args) {
        if (!ragConfig.isSeedOnStartup()) return;

        log.info("Loading knowledge from Obsidian Vault...");
        try {
            List<KnowledgeEntry> entries = vaultLoader.getAll();
            if (!entries.isEmpty()) {
                contentManager.addEntries(entries);
                log.info("Knowledge base loaded from vault: {} entries!", entries.size());
                return;
            }
        } catch (Exception e) {
            log.warn("Vault load failed, falling back to seed: {}", e.getMessage());
        }

        // Fallback: vault 为空时用硬编码内容
        if (contentManager.count() > 0) return;
        try {
            List<KnowledgeEntry> entries = createKnowledgeEntries();
            contentManager.addEntries(entries);
            log.info("Knowledge base seeded with hardcoded {} entries!", entries.size());
        } catch (Exception e) {
            log.error("Failed to seed: {}", e.getMessage());
        }
    }

    private List<KnowledgeEntry> createKnowledgeEntries() {
        List<KnowledgeEntry> list = new ArrayList<>();

        // ═══════════════════════════════════════════════════════════
        // SECTION 1: 英语启蒙 — 动物 (8 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("狗是人类的好朋友，会汪汪叫。").contentEn("Dog is a human's best friend. It barks woof woof.")
                .combinedContent("【动物】狗 (dog): 狗是人类的好朋友，会汪汪叫。Dog is a human's best friend.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("animal","dog","pet")).exampleSentence("I see a dog.").build());
        list.add(KnowledgeEntry.builder().contentZh("猫会喵喵叫，喜欢抓老鼠。").contentEn("Cat meows. It likes to catch mice.")
                .combinedContent("【动物】猫 (cat): 猫会喵喵叫。Cat meows.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("animal","cat","pet")).exampleSentence("The cat is sleeping.").build());
        list.add(KnowledgeEntry.builder().contentZh("鱼在水里游来游去。").contentEn("Fish swims in water.")
                .combinedContent("【动物】鱼 (fish): 鱼在水里游。Fish swims.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("animal","fish")).exampleSentence("Look at the fish!").build());
        list.add(KnowledgeEntry.builder().contentZh("小鸟在天上飞，有翅膀和羽毛。").contentEn("Bird flies in the sky, has wings and feathers.")
                .combinedContent("【动物】鸟 (bird): 小鸟在天上飞。Bird flies.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("animal","bird")).exampleSentence("A bird can fly.").build());
        list.add(KnowledgeEntry.builder().contentZh("兔子有长耳朵，跳来跳去很可爱。").contentEn("Rabbit has long ears and hops around.")
                .combinedContent("【动物】兔子 (rabbit): 兔子有长耳朵。Rabbit has long ears.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("animal","rabbit")).exampleSentence("The rabbit is hopping.").build());
        list.add(KnowledgeEntry.builder().contentZh("大象是最大的陆地动物，有长鼻子。").contentEn("Elephant is the largest land animal with a long trunk.")
                .combinedContent("【动物】大象 (elephant): 最大的陆地动物，有长鼻子。Elephant has a long trunk.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("animal","elephant")).exampleSentence("The elephant is big.").build());
        list.add(KnowledgeEntry.builder().contentZh("猴子喜欢爬树，吃香蕉，很调皮。").contentEn("Monkey climbs trees, eats bananas, very naughty.")
                .combinedContent("【动物】猴子 (monkey): 猴子喜欢爬树吃香蕉。Monkey climbs trees.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("animal","monkey")).exampleSentence("The monkey eats a banana.").build());
        list.add(KnowledgeEntry.builder().contentZh("熊猫是中国的国宝，黑白相间，爱吃竹子。").contentEn("Panda is China's national treasure, black and white, loves bamboo.")
                .combinedContent("【动物】熊猫 (panda): 中国的国宝，爱吃竹子。Panda loves bamboo.").topic("VOCABULARY").subTopic("ANIMALS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("animal","panda","china")).exampleSentence("The panda is eating bamboo.").build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 2: 英语启蒙 — 颜色 (6 entries, 2-4)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("红色像苹果和草莓的颜色。").contentEn("Red is the color of apples and strawberries.")
                .combinedContent("【颜色】红色 (red): 像苹果一样的颜色。Red like apples.").topic("VOCABULARY").subTopic("COLORS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("color","red")).exampleSentence("The apple is red.").build());
        list.add(KnowledgeEntry.builder().contentZh("蓝色像天空和大海的颜色。").contentEn("Blue is the color of the sky and ocean.")
                .combinedContent("【颜色】蓝色 (blue): 像天空一样的颜色。Blue like the sky.").topic("VOCABULARY").subTopic("COLORS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("color","blue")).exampleSentence("The sky is blue.").build());
        list.add(KnowledgeEntry.builder().contentZh("黄色像香蕉和太阳的颜色。").contentEn("Yellow is the color of bananas and the sun.")
                .combinedContent("【颜色】黄色 (yellow): 像香蕉一样的颜色。Yellow like bananas.").topic("VOCABULARY").subTopic("COLORS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("color","yellow")).exampleSentence("The banana is yellow.").build());
        list.add(KnowledgeEntry.builder().contentZh("绿色像树叶和青草的颜色。").contentEn("Green is the color of leaves and grass.")
                .combinedContent("【颜色】绿色 (green): 像树叶一样的颜色。Green like leaves.").topic("VOCABULARY").subTopic("COLORS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("color","green")).exampleSentence("The grass is green.").build());
        list.add(KnowledgeEntry.builder().contentZh("白色像雪和云朵的颜色。").contentEn("White is the color of snow and clouds.")
                .combinedContent("【颜色】白色 (white): 像雪一样的颜色。White like snow.").topic("VOCABULARY").subTopic("COLORS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("color","white")).exampleSentence("Snow is white.").build());
        list.add(KnowledgeEntry.builder().contentZh("黑色像夜晚和头发的颜色。").contentEn("Black is the color of night and hair.")
                .combinedContent("【颜色】黑色 (black): 像夜晚一样的颜色。Black like night.").topic("VOCABULARY").subTopic("COLORS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("color","black")).exampleSentence("The night is black.").build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 3: 英语启蒙 — 数字 (3 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("数字1到5：1-one，2-two，3-three，4-four，5-five。").contentEn("Numbers 1 to 5: one, two, three, four, five.")
                .combinedContent("【数字】1到5 (one-five): 数字1到5。Numbers 1 to 5.").topic("VOCABULARY").subTopic("NUMBERS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("number","counting")).exampleSentence("I have two hands.").build());
        list.add(KnowledgeEntry.builder().contentZh("数字6到10：6-six，7-seven，8-eight，9-nine，10-ten。").contentEn("Numbers 6 to 10: six, seven, eight, nine, ten.")
                .combinedContent("【数字】6到10 (six-ten): 数字6到10。Numbers 6 to 10.").topic("VOCABULARY").subTopic("NUMBERS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("number","counting")).exampleSentence("I have ten fingers.").build());
        list.add(KnowledgeEntry.builder().contentZh("数一数：1个苹果，2只眼睛，3只小猫。").contentEn("Count: 1 apple, 2 eyes, 3 cats.")
                .combinedContent("【数字】数数 (counting): 1个苹果，2只眼睛。Counting 1 apple, 2 eyes.").topic("VOCABULARY").subTopic("NUMBERS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("number","counting")).exampleSentence("Can you count to 3?").build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 4: 英语启蒙 — 食物 (6 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("苹果是红色的水果，甜甜的。").contentEn("Apple is a red fruit, sweet and yummy.")
                .combinedContent("【食物】苹果 (apple): 红色的水果。Apple is a red fruit.").topic("VOCABULARY").subTopic("FOOD")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("food","fruit","apple")).exampleSentence("I eat an apple.").build());
        list.add(KnowledgeEntry.builder().contentZh("苹果是红色的，也有绿色的。苹果甜甜的很好吃，富含维生素，对身体好。")
                .contentEn("Apples are red or green. They are sweet, healthy, and rich in vitamins.")
                .combinedContent("【百科】苹果 (apple): 红色或绿色的水果，富含维生素，吃苹果对身体好。Apples are healthy fruits rich in vitamins.")
                .topic("ENCYCLOPEDIA").subTopic("FOOD").ageMin(2).ageMax(7).difficulty("BEGINNER")
                .tags(List.of("apple","fruit","healthy","vitamin","红色","颜色")).build());
        list.add(KnowledgeEntry.builder().contentZh("香蕉是黄色的，苹果是红色的，葡萄是紫色的。水果有各种颜色。")
                .contentEn("Bananas are yellow. Apples are red. Grapes are purple. Fruits come in many colors.")
                .combinedContent("【百科】水果的颜色 (fruit colors): 香蕉黄色，苹果红色，葡萄紫色。Fruits have different colors.")
                .topic("ENCYCLOPEDIA").subTopic("FOOD").ageMin(2).ageMax(4).difficulty("BEGINNER")
                .tags(List.of("fruit","color","apple","banana","grape")).build());
        list.add(KnowledgeEntry.builder().contentZh("香蕉是黄色的水果，弯弯的像月亮。").contentEn("Banana is a yellow fruit, curved like the moon.")
                .combinedContent("【食物】香蕉 (banana): 黄色的水果。Banana is yellow.").topic("VOCABULARY").subTopic("FOOD")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("food","fruit","banana")).exampleSentence("I like bananas.").build());
        list.add(KnowledgeEntry.builder().contentZh("牛奶是白色的，喝了长高。").contentEn("Milk is white. Drink milk to grow tall.")
                .combinedContent("【食物】牛奶 (milk): 白色的饮料。Milk is a white drink.").topic("VOCABULARY").subTopic("FOOD")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("food","milk","drink")).exampleSentence("I drink milk.").build());
        list.add(KnowledgeEntry.builder().contentZh("水是我们每天都喝的，没有味道。").contentEn("Water is what we drink every day. It has no taste.")
                .combinedContent("【食物】水 (water): 喝的。Water is for drinking.").topic("VOCABULARY").subTopic("FOOD")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("food","water","drink")).exampleSentence("I want water.").build());
        list.add(KnowledgeEntry.builder().contentZh("鸡蛋是椭圆形的，可以煮着吃。").contentEn("Egg is oval-shaped. You can boil it and eat it.")
                .combinedContent("【食物】鸡蛋 (egg): 椭圆形的食物。Egg is oval food.").topic("VOCABULARY").subTopic("FOOD")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("food","egg")).exampleSentence("I eat an egg.").build());
        list.add(KnowledgeEntry.builder().contentZh("米饭是我们每天吃的主食。").contentEn("Rice is our daily staple food.")
                .combinedContent("【食物】米饭 (rice): 每天吃的主食。Rice is our food.").topic("VOCABULARY").subTopic("FOOD")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("food","rice")).exampleSentence("I eat rice.").build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 5: 英语启蒙 — 身体 (5 entries, 2-4)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("眼睛是用来看东西的。").contentEn("Eyes are for seeing.")
                .combinedContent("【身体】眼睛 (eye): 用来看东西。Eyes for seeing.").topic("VOCABULARY").subTopic("BODY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("body","eye")).exampleSentence("I see with my eyes.").build());
        list.add(KnowledgeEntry.builder().contentZh("鼻子是用来闻气味的。").contentEn("Nose is for smelling.")
                .combinedContent("【身体】鼻子 (nose): 用来闻气味。Nose for smelling.").topic("VOCABULARY").subTopic("BODY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("body","nose")).exampleSentence("I smell with my nose.").build());
        list.add(KnowledgeEntry.builder().contentZh("耳朵是用来听声音的。").contentEn("Ears are for hearing.")
                .combinedContent("【身体】耳朵 (ear): 用来听声音。Ears for hearing.").topic("VOCABULARY").subTopic("BODY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("body","ear")).exampleSentence("I hear with my ears.").build());
        list.add(KnowledgeEntry.builder().contentZh("嘴巴用来吃东西和说话。").contentEn("Mouth is for eating and speaking.")
                .combinedContent("【身体】嘴巴 (mouth): 用来吃东西和说话。Mouth for eating.").topic("VOCABULARY").subTopic("BODY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("body","mouth")).exampleSentence("Open your mouth.").build());
        list.add(KnowledgeEntry.builder().contentZh("手用来拿东西和画画。").contentEn("Hands are for holding and drawing.")
                .combinedContent("【身体】手 (hand): 用来拿东西。Hands for holding.").topic("VOCABULARY").subTopic("BODY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("body","hand")).exampleSentence("Wave your hand.").build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 6: 英语启蒙 — 家庭 (4 entries, 2-4)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("妈妈是照顾我们的人。").contentEn("Mother is the one who takes care of us.")
                .combinedContent("【家庭】妈妈 (mother): 照顾我们的人。Mother takes care of us.").topic("VOCABULARY").subTopic("FAMILY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("family","mother")).exampleSentence("I love my mother.").build());
        list.add(KnowledgeEntry.builder().contentZh("爸爸是陪我们玩的人。").contentEn("Father is the one who plays with us.")
                .combinedContent("【家庭】爸爸 (father): 陪我们玩的人。Father plays with us.").topic("VOCABULARY").subTopic("FAMILY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("family","father")).exampleSentence("My father is tall.").build());
        list.add(KnowledgeEntry.builder().contentZh("姐姐是比我大的女孩子。").contentEn("Sister is an older girl in the family.")
                .combinedContent("【家庭】姐姐/妹妹 (sister): 家里的女孩子。Sister is a girl.").topic("VOCABULARY").subTopic("FAMILY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("family","sister")).exampleSentence("My sister is kind.").build());
        list.add(KnowledgeEntry.builder().contentZh("哥哥是比我大的男孩子。").contentEn("Brother is an older boy in the family.")
                .combinedContent("【家庭】哥哥/弟弟 (brother): 家里的男孩子。Brother is a boy.").topic("VOCABULARY").subTopic("FAMILY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("family","brother")).exampleSentence("My brother runs fast.").build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 7: 儿童百科 — 自然 (10 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        // 2-4 岁简单版
        list.add(KnowledgeEntry.builder().contentZh("太阳在天上，给我们光和温暖。").contentEn("The sun gives us light and warmth.")
                .combinedContent("【百科】太阳：给我们光和温暖。The sun gives light and warmth.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(2).ageMax(4).difficulty("BEGINNER").tags(List.of("nature","sun","sky")).build());
        list.add(KnowledgeEntry.builder().contentZh("月亮晚上出现，有时候圆有时候弯。").contentEn("The moon comes out at night. Sometimes round, sometimes curved.")
                .combinedContent("【百科】月亮：晚上出现。The moon at night.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(2).ageMax(4).difficulty("BEGINNER").tags(List.of("nature","moon","night")).build());
        list.add(KnowledgeEntry.builder().contentZh("雨从天上落下来，让花草长大。").contentEn("Rain falls from the sky and helps plants grow.")
                .combinedContent("【百科】雨：从天上来，让花草长大。Rain helps plants grow.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(2).ageMax(4).difficulty("BEGINNER").tags(List.of("weather","rain","water")).build());
        list.add(KnowledgeEntry.builder().contentZh("彩虹有七种颜色，出现在雨后。").contentEn("Rainbow has seven colors, appears after rain.")
                .combinedContent("【百科】彩虹：七种颜色，雨后出现。Rainbow has 7 colors.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(2).ageMax(4).difficulty("BEGINNER").tags(List.of("weather","rainbow","color")).build());
        list.add(KnowledgeEntry.builder().contentZh("云朵在天上飘，有白色和灰色的。").contentEn("Clouds float in the sky. White and gray.")
                .combinedContent("【百科】云：在天上飘。Clouds float in the sky.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(2).ageMax(4).difficulty("BEGINNER").tags(List.of("weather","cloud","sky")).build());
        // 5-7 岁深入版
        list.add(KnowledgeEntry.builder().contentZh("天空是蓝色的，因为太阳光在空气中散开，蓝色散得最多，所以我们看到天空是蓝色的。").contentEn("The sky is blue because sunlight scatters in the air, and blue scatters the most.")
                .combinedContent("【百科】为什么天空是蓝色的？太阳光在空气中散开，蓝色散得最多。Why is the sky blue? Blue light scatters most.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","sky","why","light")).build());
        list.add(KnowledgeEntry.builder().contentZh("植物长大需要三样东西：阳光、水和土壤里的营养。种子先发芽，再长成小苗。").contentEn("Plants need three things: sunlight, water, and soil nutrients. Seeds sprout first.")
                .combinedContent("【百科】植物怎么长大？需要阳光、水和营养。Plants need sunlight, water, nutrients.").topic("ENCYCLOPEDIA").subTopic("PLANTS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","plant","grow","seed")).build());
        list.add(KnowledgeEntry.builder().contentZh("鱼用鳃呼吸，鳃可以把水里的空气吸到身体里，所以鱼可以在水里待着。").contentEn("Fish breathe with gills. Gills take oxygen from water.")
                .combinedContent("【百科】鱼怎么呼吸？用鳃呼吸。Fish breathe with gills.").topic("ENCYCLOPEDIA").subTopic("ANIMALS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","fish","breathe","water")).build());
        list.add(KnowledgeEntry.builder().contentZh("毛毛虫变成蝴蝶：先吃叶子长大，然后变成蛹，最后变成漂亮的蝴蝶飞出来。").contentEn("Caterpillar becomes a butterfly: eats leaves, becomes a pupa, then flies out as a butterfly.")
                .combinedContent("【百科】毛毛虫怎么变蝴蝶？吃叶子→变蛹→变蝴蝶。Caterpillar to butterfly.").topic("ENCYCLOPEDIA").subTopic("ANIMALS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","butterfly","caterpillar")).build());
        list.add(KnowledgeEntry.builder().contentZh("蜜蜂采花蜜做成蜂蜜，还会帮花朵传播花粉。").contentEn("Bees collect nectar to make honey and help flowers pollinate.")
                .combinedContent("【百科】蜜蜂怎么酿蜜？采花蜜做成蜂蜜。Bees make honey from nectar.").topic("ENCYCLOPEDIA").subTopic("ANIMALS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","bee","honey","flower")).build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 8: 儿童百科 — 天文与身体 (5 entries, 5-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("星星是遥远的太阳，它们自己在发光。晚上我们才能看到星星。").contentEn("Stars are distant suns that shine their own light. We see them at night.")
                .combinedContent("【百科】星星是什么？遥远的太阳。Stars are distant suns.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","star","space","night")).build());
        list.add(KnowledgeEntry.builder().contentZh("月亮本身不发光，它反射太阳的光。月亮的形状会变化。").contentEn("The moon does not shine itself. It reflects sunlight. Its shape changes.")
                .combinedContent("【百科】月亮为什么发光？反射太阳的光。The moon reflects sunlight.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","moon","space")).build());
        list.add(KnowledgeEntry.builder().contentZh("树叶秋天变黄掉落，是因为天变冷了，树要节省能量过冬。").contentEn("Leaves turn yellow and fall in autumn because trees save energy for winter.")
                .combinedContent("【百科】树叶为什么秋天变黄掉落？树要过冬啦。Why leaves fall in autumn.").topic("ENCYCLOPEDIA").subTopic("PLANTS")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","leaf","autumn","season")).build());
        list.add(KnowledgeEntry.builder().contentZh("人有两只手、两只脚、一个头。身体里有很多骨头支撑我们。").contentEn("We have two hands, two feet, and one head. Bones support our body.")
                .combinedContent("【百科】我们的身体：头、手、脚和骨头。Our body: head, hands, feet, bones.").topic("ENCYCLOPEDIA").subTopic("BODY")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("body","science","human")).build());
        list.add(KnowledgeEntry.builder().contentZh("影子是因为光被身体挡住形成的。有光的地方就有影子。").contentEn("Shadows form when light is blocked by your body. Light creates shadows.")
                .combinedContent("【百科】影子怎么来的？光被挡住就有了影子。Shadows form when light is blocked.").topic("ENCYCLOPEDIA").subTopic("NATURE")
                .ageMin(5).ageMax(7).difficulty("INTERMEDIATE").tags(List.of("science","shadow","light")).build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 9: 日常生活 — 礼貌 (4 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("见到别人要说你好，收到东西要说谢谢。").contentEn("Say hello when meeting someone. Say thank you when receiving something.")
                .combinedContent("【礼貌】打招呼和感谢：说你好和谢谢。Say hello and thank you.").topic("DAILY_LIFE").subTopic("MANNERS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("manners","polite","daily","hello")).build());
        list.add(KnowledgeEntry.builder().contentZh("不小心碰到别人要说对不起。").contentEn("Say sorry when you accidentally bump into someone.")
                .combinedContent("【礼貌】道歉：说对不起。Say sorry.").topic("DAILY_LIFE").subTopic("MANNERS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("manners","polite","sorry")).build());
        list.add(KnowledgeEntry.builder().contentZh("和小朋友一起玩要分享玩具。").contentEn("Share toys when playing with friends.")
                .combinedContent("【礼貌】分享：一起玩要分享玩具。Share toys with friends.").topic("DAILY_LIFE").subTopic("MANNERS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("manners","share","play")).build());
        list.add(KnowledgeEntry.builder().contentZh("玩完玩具要收拾好，放回原位。").contentEn("Clean up toys after playing and put them back.")
                .combinedContent("【礼貌】收拾：玩完要收拾玩具。Clean up after playing.").topic("DAILY_LIFE").subTopic("MANNERS")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("manners","clean","tidy")).build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 10: 日常生活 — 卫生 (4 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("吃饭前和上完厕所后都要洗手。").contentEn("Wash hands before eating and after using the toilet.")
                .combinedContent("【卫生】洗手：饭前便后要洗手。Wash hands.").topic("DAILY_LIFE").subTopic("HYGIENE")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("hygiene","health","hand","wash")).build());
        list.add(KnowledgeEntry.builder().contentZh("每天早晚要刷牙，保护牙齿健康。").contentEn("Brush teeth every morning and night to keep them healthy.")
                .combinedContent("【卫生】刷牙：早晚刷牙保护牙齿。Brush teeth.").topic("DAILY_LIFE").subTopic("HYGIENE")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("hygiene","health","teeth","brush")).build());
        list.add(KnowledgeEntry.builder().contentZh("打喷嚏时要捂住嘴巴，不要对着别人。").contentEn("Cover your mouth when sneezing, don't sneeze at others.")
                .combinedContent("【卫生】打喷嚏：捂住嘴巴。Cover mouth when sneezing.").topic("DAILY_LIFE").subTopic("HYGIENE")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("hygiene","health","sneeze")).build());
        list.add(KnowledgeEntry.builder().contentZh("上完厕所要冲水，然后洗手。").contentEn("Flush the toilet after using it, then wash hands.")
                .combinedContent("【卫生】厕所：冲水洗手。Flush and wash.").topic("DAILY_LIFE").subTopic("HYGIENE")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("hygiene","toilet","flush")).build());

        // ═══════════════════════════════════════════════════════════
        // SECTION 11: 日常生活 — 安全 (4 entries, 2-7)
        // ═══════════════════════════════════════════════════════════
        list.add(KnowledgeEntry.builder().contentZh("不要跟陌生人走，不吃陌生人给的东西。").contentEn("Don't go with strangers. Don't take things from strangers.")
                .combinedContent("【安全】陌生人：不跟陌生人走。Don't go with strangers.").topic("DAILY_LIFE").subTopic("SAFETY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("safety","stranger","danger")).build());
        list.add(KnowledgeEntry.builder().contentZh("过马路要牵着大人的手，看红绿灯。").contentEn("Hold an adult's hand when crossing the street. Look at traffic lights.")
                .combinedContent("【安全】过马路：牵大人的手，看红绿灯。Cross street safely.").topic("DAILY_LIFE").subTopic("SAFETY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("safety","street","traffic")).build());
        list.add(KnowledgeEntry.builder().contentZh("热水和火很危险，不要自己去碰。").contentEn("Hot water and fire are dangerous. Don't touch them.")
                .combinedContent("【安全】热和火：很危险不要碰。Hot and fire are dangerous.").topic("DAILY_LIFE").subTopic("SAFETY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("safety","hot","fire","danger")).build());
        list.add(KnowledgeEntry.builder().contentZh("不要把很小的东西放进鼻子或嘴里。").contentEn("Don't put small things in your nose or mouth.")
                .combinedContent("【安全】小东西：不要放进鼻子或嘴里。Don't put small things in mouth.").topic("DAILY_LIFE").subTopic("SAFETY")
                .ageMin(2).ageMax(7).difficulty("BEGINNER").tags(List.of("safety","small","danger")).build());

        log.info("Created {} knowledge entries for seeding", list.size());
        return list;
    }
}
