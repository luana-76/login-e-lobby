# Chamado por /trigger zs_bedrock: liga ou desliga o HUD simples (sem ícones) para quem digitou.
execute if entity @s[tag=zs_simples] run tag @s add zs_voltar
execute unless entity @s[tag=zs_voltar] run tag @s add zs_simples
execute if entity @s[tag=zs_voltar] run tag @s remove zs_simples
tag @s remove zs_voltar
scoreboard players set @s zs_bedrock 0
execute if entity @s[tag=zs_simples] run tellraw @s {"text":"HUD simples ligado (sem ícones). Digite /trigger zs_bedrock para voltar.","color":"gray"}
execute unless entity @s[tag=zs_simples] run tellraw @s {"text":"HUD com ícones ligado. Digite /trigger zs_bedrock para trocar.","color":"gray"}
