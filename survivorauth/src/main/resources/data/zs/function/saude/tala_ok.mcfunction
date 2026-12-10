scoreboard players set @s zs_perna 0
clear @s minecraft:warped_fungus_on_a_stick[minecraft:custom_data~{zs_item:"tala"}] 1
effect clear @s minecraft:conduit_power
effect clear @s minecraft:slowness
playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 1 0.8
tellraw @s [{"text":"\uE007","font":"zs:icones","color":"green"},{"text":" "},{"text":"Você imobilizou a perna.","color":"gray"}]
