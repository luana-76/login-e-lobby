scoreboard players set @s zs_infec 1
playsound minecraft:entity.zombie.infect master @s ~ ~ ~ 1 0.8
tellraw @s [{"text":"\uE003","font":"zs:icones","color":"#7cb342"},{"text":" "},{"text":"Você foi infectado. Coma uma maçã dourada antes de sucumbir.","color":"gray"}]
# efeito de pocao 'Infecção' (sem fim ate curar ou morrer)
effect give @s minecraft:hero_of_the_village infinite 0 true
